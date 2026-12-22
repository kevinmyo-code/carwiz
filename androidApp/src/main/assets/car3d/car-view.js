const vertexSource = `#version 300 es
precision highp float; precision highp int; precision highp usampler2D;
uniform usampler2D splats; uniform mat4 view, proj; uniform vec2 viewport, focal; uniform vec3 low, high; uniform vec2 scaleLog;
in vec2 corner; in uint index; out vec4 colour; out vec2 spot;
void main() {
  uvec4 t = texelFetch(splats, ivec2(index & 1023u, index >> 10), 0);
  vec3 centre = mix(low, high, vec3(t.x & 65535u, t.x >> 16, t.y & 65535u) / 65535.);
  vec4 cam = view * vec4(centre, 1.); vec4 clip = proj * cam;
  gl_Position = vec4(0., 0., 2., 1.);
  if (clip.w <= 0. || abs(clip.x) > 1.2 * clip.w || abs(clip.y) > 1.2 * clip.w) return;
  vec3 scale = exp(mix(vec3(scaleLog.x), vec3(scaleLog.y), vec3((t.y >> 16) & 255u, t.y >> 24, t.z & 255u) / 255.));
  vec3 q = vec3((t.z >> 8) & 255u, (t.z >> 16) & 255u, t.z >> 24) / 127.5 - 1.;
  float w = sqrt(max(0., 1. - dot(q, q)));
  mat3 turn = mat3(1.-2.*(q.y*q.y+q.z*q.z), 2.*(q.x*q.y+w*q.z), 2.*(q.x*q.z-w*q.y),
                   2.*(q.x*q.y-w*q.z), 1.-2.*(q.x*q.x+q.z*q.z), 2.*(q.y*q.z+w*q.x),
                   2.*(q.x*q.z+w*q.y), 2.*(q.y*q.z-w*q.x), 1.-2.*(q.x*q.x+q.y*q.y));
  mat3 m = mat3(view) * turn; m[0] *= scale.x; m[1] *= scale.y; m[2] *= scale.z;
  float z = -cam.z;
  vec3 a = vec3(m[0].x, m[1].x, m[2].x), b = vec3(m[0].y, m[1].y, m[2].y), c = vec3(m[0].z, m[1].z, m[2].z);
  vec3 u = focal.x * (a + c * cam.x / z) / z, v = focal.y * (b + c * cam.y / z) / z;
  float xx = dot(u, u) + .3, yy = dot(v, v) + .3, xy = dot(u, v);
  float mid = .5 * (xx + yy), gap = length(vec2(.5 * (xx - yy), xy));
  float l1 = mid + gap, l2 = max(mid - gap, .1);
  vec2 axis = abs(xy) < 1e-5 ? (xx >= yy ? vec2(1., 0.) : vec2(0., 1.)) : normalize(vec2(xy, l1 - xx));
  vec2 major = min(sqrt(2. * l1), 1024.) * axis, minor = min(sqrt(2. * l2), 1024.) * vec2(axis.y, -axis.x);
  spot = corner * 2.;
  colour = vec4(uvec4(t.w, t.w >> 8, t.w >> 16, t.w >> 24) & 255u) / 255.;
  gl_Position = vec4(clip.xy / clip.w + (spot.x * major + spot.y * minor) * 2. / viewport, clip.z / clip.w, 1.);
}`;
const fragmentSource = `#version 300 es
precision highp float; in vec4 colour; in vec2 spot; out vec4 paint;
void main() { float d = dot(spot, spot); if (d > 4.) discard; float a = exp(-d) * colour.a; paint = vec4(colour.rgb * a, a); }`;
const shadowVertex = `#version 300 es
uniform mat4 view, proj; uniform vec2 footprint; in vec2 corner; out vec2 spot;
void main() { spot = corner * 1.5; gl_Position = proj * view * vec4(spot.x * footprint.x, 0., spot.y * footprint.y, 1.); }`;
const shadowFragment = `#version 300 es
precision highp float; in vec2 spot; uniform vec2 footprint; out vec4 paint;
void main() { vec2 d = max(abs(spot * footprint) - footprint * .7, 0.); paint = vec4(0., 0., 0., .36 * exp(-dot(d, d) * 7.)); }`;

const sorterSource = `let xyz, count;
onmessage = ({ data }) => {
  if (data.xyz) { xyz = data.xyz; count = xyz.length / 3; return; }
  const [a, b, c] = data.toward, depth = new Float32Array(count); let low = 1e9, high = -1e9;
  for (let i = 0; i < count; i++) { const d = a * xyz[3*i] + b * xyz[3*i+1] + c * xyz[3*i+2]; depth[i] = d; if (d < low) low = d; if (d > high) high = d; }
  const starts = new Uint32Array(65537), keys = new Uint16Array(count), k = 65535 / (high - low || 1);
  for (let i = 0; i < count; i++) { keys[i] = (depth[i] - low) * k; starts[keys[i] + 1]++; }
  for (let i = 0; i < 65536; i++) starts[i + 1] += starts[i];
  const order = new Uint32Array(count); for (let i = 0; i < count; i++) order[starts[keys[i]]++] = i;
  postMessage(order, [order.buffer]);
};`;

const clamp = (v, a, b) => Math.min(b, Math.max(a, v));
const dot = (a, b) => a[0] * b[0] + a[1] * b[1] + a[2] * b[2];

export class CarView {
  constructor(canvas, bytes, meta, footprint) {
    this.canvas = canvas; this.meta = meta; this.footprint = footprint; this.count = meta.count;
    this.camera = { yaw: 0.75, pitch: 0.22, distance: 8, target: [0, 0.75, 0] };
    this.onframe = () => {}; this.ontap = () => {}; this.onlost = () => {};
    this.unpack(bytes); this.start(bytes); this.listen();
    new ResizeObserver(() => this.draw()).observe(canvas);
  }
  unpack(bytes) {
    const words = new Uint16Array(bytes), { min, max } = this.meta; this.xyz = new Float32Array(this.count * 3);
    for (let i = 0; i < this.count; i++) for (let a = 0; a < 3; a++) this.xyz[3 * i + a] = min[a] + (max[a] - min[a]) * words[8 * i + a] / 65535;
    this.packed = new Uint8Array(bytes);
  }
  program(vertex, fragment) {
    const gl = this.gl, p = gl.createProgram();
    for (const [type, source] of [[gl.VERTEX_SHADER, vertex], [gl.FRAGMENT_SHADER, fragment]]) {
      const s = gl.createShader(type); gl.shaderSource(s, source); gl.compileShader(s);
      if (!gl.getShaderParameter(s, gl.COMPILE_STATUS)) throw Error(gl.getShaderInfoLog(s));
      gl.attachShader(p, s);
    }
    gl.bindAttribLocation(p, 0, 'corner'); gl.bindAttribLocation(p, 1, 'index'); gl.linkProgram(p);
    if (!gl.getProgramParameter(p, gl.LINK_STATUS)) throw Error(gl.getProgramInfoLog(p));
    return { p, at: name => gl.getUniformLocation(p, name) };
  }
  start(bytes) {
    const gl = this.gl = this.canvas.getContext('webgl2', { antialias: false, alpha: true, premultipliedAlpha: true });
    if (!gl) throw Error('This browser cannot show 3D.');
    this.car = this.program(vertexSource, fragmentSource); this.shadow = this.program(shadowVertex, shadowFragment);
    const rows = Math.ceil(this.count / 1024), texels = new Uint32Array(1024 * rows * 4); texels.set(new Uint32Array(bytes));
    gl.bindTexture(gl.TEXTURE_2D, gl.createTexture());
    gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA32UI, 1024, rows, 0, gl.RGBA_INTEGER, gl.UNSIGNED_INT, texels);
    for (const f of [gl.TEXTURE_MIN_FILTER, gl.TEXTURE_MAG_FILTER]) gl.texParameteri(gl.TEXTURE_2D, f, gl.NEAREST);
    gl.bindBuffer(gl.ARRAY_BUFFER, gl.createBuffer()); gl.bufferData(gl.ARRAY_BUFFER, new Float32Array([-1, -1, 1, -1, -1, 1, 1, 1]), gl.STATIC_DRAW);
    gl.enableVertexAttribArray(0); gl.vertexAttribPointer(0, 2, gl.FLOAT, false, 0, 0);
    this.order = gl.createBuffer(); gl.bindBuffer(gl.ARRAY_BUFFER, this.order);
    gl.bufferData(gl.ARRAY_BUFFER, this.count * 4, gl.DYNAMIC_DRAW);
    gl.enableVertexAttribArray(1); gl.vertexAttribIPointer(1, 1, gl.UNSIGNED_INT, 0, 0); gl.vertexAttribDivisor(1, 1);
    gl.enable(gl.BLEND); gl.blendFunc(gl.ONE, gl.ONE_MINUS_SRC_ALPHA); gl.disable(gl.DEPTH_TEST);
    this.sorter = new Worker(URL.createObjectURL(new Blob([sorterSource], { type: 'text/javascript' })));
    this.sorter.onmessage = ({ data }) => {
      gl.bindBuffer(gl.ARRAY_BUFFER, this.order); gl.bufferSubData(gl.ARRAY_BUFFER, 0, data);
      this.sorting = false; this.sorted = true; this.draw();
    };
    this.sorter.postMessage({ xyz: this.xyz });
  }
  matrices() {
    const { yaw, pitch, distance, target } = this.camera, cp = Math.cos(pitch), back = [cp * Math.cos(yaw), Math.sin(pitch), cp * Math.sin(yaw)];
    const eye = target.map((t, i) => t + back[i] * distance), right = [Math.sin(yaw), 0, -Math.cos(yaw)];
    const up = [back[1] * right[2] - back[2] * right[1], back[2] * right[0] - back[0] * right[2], back[0] * right[1] - back[1] * right[0]];
    const w = this.canvas.clientWidth || 1, h = this.canvas.clientHeight || 1, fy = Math.min(2.9, 2.55 * w / h), fx = fy * h / w;
    const n = 0.1, r = 60;
    return { eye, back, right, up, w, h, fx, fy,
      view: [right[0], up[0], back[0], 0, right[1], up[1], back[1], 0, right[2], up[2], back[2], 0, -dot(right, eye), -dot(up, eye), -dot(back, eye), 1],
      proj: [fx, 0, 0, 0, 0, fy, 0, 0, 0, 0, (r + n) / (n - r), -1, 0, 0, 2 * r * n / (n - r), 0] };
  }
  project(m, p) {
    const d = p.map((v, i) => v - m.eye[i]), z = -dot(d, m.back);
    return { x: (dot(d, m.right) * m.fx / z * 0.5 + 0.5) * m.w, y: (0.5 - dot(d, m.up) * m.fy / z * 0.5) * m.h, z };
  }
  draw() { if (!this.queued) { this.queued = true; requestAnimationFrame(() => { this.queued = false; this.paint(); }); } }
  paint() {
    const gl = this.gl, m = this.matrices(), dpr = Math.min(devicePixelRatio || 1, 1.5), W = Math.round(m.w * dpr), H = Math.round(m.h * dpr);
    if (this.canvas.width !== W || this.canvas.height !== H) { this.canvas.width = W; this.canvas.height = H; }
    const toward = m.back; if (!this.sorting && (!this.last || dot(toward, this.last) < 0.9995)) { this.sorting = true; this.last = toward; this.sorter.postMessage({ toward }); }
    gl.viewport(0, 0, W, H); gl.clearColor(0, 0, 0, 0); gl.clear(gl.COLOR_BUFFER_BIT);
    gl.useProgram(this.shadow.p); gl.uniformMatrix4fv(this.shadow.at('view'), false, m.view); gl.uniformMatrix4fv(this.shadow.at('proj'), false, m.proj);
    gl.uniform2fv(this.shadow.at('footprint'), this.footprint); gl.drawArrays(gl.TRIANGLE_STRIP, 0, 4);
    if (this.sorted) {
      const c = this.car; gl.useProgram(c.p); gl.uniformMatrix4fv(c.at('view'), false, m.view); gl.uniformMatrix4fv(c.at('proj'), false, m.proj);
      gl.uniform2f(c.at('viewport'), W, H); gl.uniform2f(c.at('focal'), m.fx * W / 2, m.fy * H / 2);
      gl.uniform3fv(c.at('low'), this.meta.min); gl.uniform3fv(c.at('high'), this.meta.max); gl.uniform2fv(c.at('scaleLog'), this.meta.scaleLog);
      gl.drawArraysInstanced(gl.TRIANGLE_STRIP, 0, 4, this.count);
    }
    this.onframe(m);
  }
  ray(x, y) {
    const m = this.matrices(), across = (2 * x / m.w - 1) / m.fx, along = (1 - 2 * y / m.h) / m.fy;
    const d = m.back.map((b, i) => -b + m.right[i] * across + m.up[i] * along), long = Math.hypot(...d);
    return { eye: m.eye, toward: d.map(v => v / long) };
  }
  pick(x, y) {
    const { eye, toward } = this.ray(x, y), hits = [], [low, high] = this.meta.scaleLog, size = b => Math.exp(low + (high - low) * b / 255);
    for (let i = 0; i < this.count; i++) {
      const dx = this.xyz[3 * i] - eye[0], dy = this.xyz[3 * i + 1] - eye[1], dz = this.xyz[3 * i + 2] - eye[2];
      const along = dx * toward[0] + dy * toward[1] + dz * toward[2], off = dx * dx + dy * dy + dz * dz - along * along;
      if (along < 0 || off > 0.04) continue;
      const k = 16 * i, wide = (size(this.packed[k + 6]) + size(this.packed[k + 7]) + size(this.packed[k + 8])) / 2;
      const solid = this.packed[k + 15] / 255 * Math.exp(-off / (2 * wide * wide)); if (solid > 0.02) hits.push([along, solid]);
    }
    hits.sort((a, b) => a[0] - b[0]); let clear = 1;
    for (const [along, solid] of hits) { clear *= 1 - solid; if (clear < 0.5) return { eye, toward, along }; }
    return null;
  }
  flyTo(to) {
    cancelAnimationFrame(this.flight); const from = structuredClone(this.camera), began = performance.now();
    const turn = to.yaw === undefined ? 0 : Math.atan2(Math.sin(to.yaw - from.yaw), Math.cos(to.yaw - from.yaw));
    const time = matchMedia('(prefers-reduced-motion: reduce)').matches ? 0 : 650;
    const step = now => {
      const t = time ? clamp((now - began) / time, 0, 1) : 1, e = 1 - (1 - t) ** 3, mix = (a, b) => b === undefined ? a : a + (b - a) * e;
      this.camera = { yaw: from.yaw + turn * e, pitch: mix(from.pitch, to.pitch), distance: mix(from.distance, to.distance), target: from.target.map((v, i) => mix(v, to.target?.[i])) };
      this.draw(); if (t < 1) this.flight = requestAnimationFrame(step);
    };
    this.flight = requestAnimationFrame(step);
  }
  orbit(dx, dy) { const c = this.camera; c.yaw += dx * 0.008; c.pitch = clamp(c.pitch + dy * 0.006, 0.02, 1.45); this.draw(); }
  zoom(by) { this.camera.distance = clamp(this.camera.distance * by, 1.6, 14); this.draw(); }
  pan(dx, dy) {
    const m = this.matrices(), k = 2 * this.camera.distance / (m.fy * m.h), t = this.camera.target;
    for (let i = 0; i < 3; i++) t[i] += (-dx * m.right[i] + dy * m.up[i]) * k;
    t[0] = clamp(t[0], -3, 3); t[1] = clamp(t[1], 0, 2); t[2] = clamp(t[2], -1.6, 1.6); this.draw();
  }
  listen() {
    const c = this.canvas, held = new Map(); let moved = 0;
    c.addEventListener('pointerdown', e => { cancelAnimationFrame(this.flight); c.setPointerCapture(e.pointerId); if (!held.size) moved = 0; held.set(e.pointerId, [e.clientX, e.clientY]); });
    c.addEventListener('pointermove', e => {
      const was = held.get(e.pointerId); if (!was) return;
      const dx = e.clientX - was[0], dy = e.clientY - was[1]; moved += Math.abs(dx) + Math.abs(dy);
      if (held.size === 1) { if (e.shiftKey || e.buttons === 2) this.pan(dx, dy); else this.orbit(dx, dy); }
      else {
        const other = [...held].find(([id]) => id !== e.pointerId)[1];
        this.zoom(Math.hypot(was[0] - other[0], was[1] - other[1]) / Math.max(1, Math.hypot(e.clientX - other[0], e.clientY - other[1]))); this.pan(dx / 2, dy / 2);
      }
      held.set(e.pointerId, [e.clientX, e.clientY]);
    });
    const lift = e => {
      const one = held.size === 1; held.delete(e.pointerId);
      if (e.type === 'pointerup' && one && moved < 8) { const r = c.getBoundingClientRect(), x = e.clientX - r.left, y = e.clientY - r.top; this.ontap(this.pick(x, y), x, y); }
    };
    c.addEventListener('pointerup', lift); c.addEventListener('pointercancel', lift);
    c.addEventListener('webglcontextlost', () => this.onlost());
    c.addEventListener('contextmenu', e => e.preventDefault());
    c.addEventListener('wheel', e => { e.preventDefault(); this.zoom(Math.exp(clamp(e.deltaY, -120, 120) * 0.0016)); }, { passive: false });
  }
}
