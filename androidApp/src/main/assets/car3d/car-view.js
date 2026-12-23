import {
  ACESFilmicToneMapping, Box3, CanvasTexture, DirectionalLight, GLTFLoader, Mesh, MeshBasicMaterial, MeshoptDecoder, PerspectiveCamera,
  PlaneGeometry, PMREMGenerator, Raycaster, RoomEnvironment, Scene, Vector2, Vector3, WebGLRenderer,
} from './three.js';

const lens = { angle: 30, near: 0.1, far: 60 };
const tilt = [0.02, 1.45], reach = [3, 16];
const chosenGlow = { colour: '#1E8469', strength: 0.55 };
const clamp = (v, [low, high]) => Math.min(high, Math.max(low, v));

export class CarView {
  constructor(canvas) {
    this.canvas = canvas;
    this.camera = { yaw: 0, pitch: 0.16, distance: 8, target: [0, 0.75, 0] };
    this.onframe = () => {};
    this.onlost = () => {};
    this.renderer = new WebGLRenderer({ canvas, antialias: true, alpha: true });
    this.renderer.setPixelRatio(Math.min(devicePixelRatio || 1, 2));
    this.renderer.toneMapping = ACESFilmicToneMapping;
    this.renderer.toneMappingExposure = 1.05;
    this.eye = new PerspectiveCamera(lens.angle, 1, lens.near, lens.far);
    this.scene = new Scene();
    this.scene.environment = new PMREMGenerator(this.renderer).fromScene(new RoomEnvironment(), 0.03).texture;
    this.scene.environmentIntensity = 0.8;
    const sun = new DirectionalLight('#fff', 1.6);
    sun.position.set(3, 7, -5);
    this.scene.add(sun);
    canvas.addEventListener('webglcontextlost', () => this.onlost());
    new ResizeObserver(() => this.draw()).observe(canvas);
  }

  async show(bytes) {
    const { scene: car } = await new GLTFLoader().setMeshoptDecoder(MeshoptDecoder).parseAsync(bytes, '');
    this.car = car;
    this.parts = new Map();
    this.painted = [];
    car.traverse(mesh => { if (mesh.isMesh) this.take(mesh); });
    this.box = new Box3().setFromObject(car);
    this.size = this.box.getSize(new Vector3());
    this.middle = this.box.getCenter(new Vector3());
    this.scene.add(car, this.shadow());
  }

  take(mesh) {
    let named = mesh;
    while (!named.name.includes('|') && named.parent) named = named.parent;
    const part = named.name.split('|')[0], material = mesh.material = mesh.material.clone();
    mesh.userData.part = part;
    this.parts.set(part, [...this.parts.get(part) ?? [], mesh]);
    if (material.name === 'paint') this.painted.push(material);
    if (material.name === 'glass') Object.assign(material, { transparent: true, depthWrite: false });
  }

  shadow() {
    const shade = document.createElement('canvas'), pen = shade.getContext('2d');
    shade.width = 256; shade.height = 128;
    const fade = pen.createRadialGradient(64, 64, 0, 64, 64, 64);
    for (const [at, dark] of [[0, 0.62], [0.55, 0.5], [0.8, 0.16], [1, 0]]) fade.addColorStop(at, `rgba(0,0,0,${dark})`);
    pen.scale(2, 1); pen.fillStyle = fade; pen.fillRect(0, 0, 128, 128);
    const ground = new Mesh(new PlaneGeometry(this.size.x * 1.2, this.size.z * 1.45), new MeshBasicMaterial({ map: new CanvasTexture(shade), transparent: true, depthWrite: false }));
    ground.rotation.x = -Math.PI / 2;
    ground.position.set(this.middle.x, 0.004, this.middle.z);
    return ground;
  }

  faceOf(part, out) {
    const meshes = this.parts.get(part);
    if (!meshes) return;
    const middle = meshes.reduce((box, mesh) => box.expandByObject(mesh), new Box3()).getCenter(new Vector3());
    const toward = new Vector3(...out).normalize(), outside = middle.clone().addScaledVector(toward, lens.far);
    const seen = new Raycaster(outside, toward.negate()).intersectObjects(meshes, false)[0];
    return (seen?.point ?? middle).toArray();
  }

  paint(colour) {
    for (const material of this.painted) material.color.set(colour);
    this.draw();
  }

  glow(part) {
    for (const [name, meshes] of this.parts) for (const { material } of meshes) {
      if (!material.emissive) continue;
      material.emissive.set(name === part ? chosenGlow.colour : '#000');
      material.emissiveIntensity = chosenGlow.strength;
    }
    this.draw();
  }

  aim() {
    const { yaw, pitch, distance, target } = this.camera, flat = Math.cos(pitch) * distance;
    const wide = this.canvas.clientWidth || 1, high = this.canvas.clientHeight || 1;
    this.eye.aspect = wide / high;
    this.eye.position.set(target[0] + flat * Math.cos(yaw), target[1] + Math.sin(pitch) * distance, target[2] + flat * Math.sin(yaw));
    this.eye.lookAt(...target);
    this.eye.updateProjectionMatrix();
    this.eye.updateMatrixWorld();
    return { wide, high };
  }

  distanceToFit(length, height, fill) {
    const half = Math.tan(lens.angle * Math.PI / 360), { wide, high } = this.aim();
    return Math.max(length / 2 / (half * wide / high), height / 2 / half) / fill + this.size.z / 2;
  }

  project([x, y, z]) {
    const { wide, high } = this.aim(), spot = new Vector3(x, y, z).project(this.eye);
    return { x: (spot.x + 1) / 2 * wide, y: (1 - spot.y) / 2 * high, seen: Math.abs(spot.x) < 1 && Math.abs(spot.y) < 1 && spot.z < 1 };
  }

  pick(x, y) {
    const { wide, high } = this.aim(), ray = new Raycaster();
    ray.setFromCamera(new Vector2(x / wide * 2 - 1, 1 - y / high * 2), this.eye);
    return ray.intersectObject(this.car, true)[0]?.object.userData.part;
  }

  draw() {
    if (this.queued || !this.car) return;
    this.queued = true;
    requestAnimationFrame(() => { this.queued = false; this.render(); });
  }

  render() {
    const { wide, high } = this.aim(), size = this.renderer.getSize(new Vector2());
    if (size.x !== wide || size.y !== high) this.renderer.setSize(wide, high, false);
    this.renderer.render(this.scene, this.eye);
    this.onframe();
  }

  flyTo(to) {
    cancelAnimationFrame(this.flight);
    const from = structuredClone(this.camera), began = performance.now();
    const turn = to.yaw === undefined ? 0 : Math.atan2(Math.sin(to.yaw - from.yaw), Math.cos(to.yaw - from.yaw));
    const time = matchMedia('(prefers-reduced-motion: reduce)').matches ? 0 : 650;
    const step = now => {
      const t = time ? clamp((now - began) / time, [0, 1]) : 1, e = 1 - (1 - t) ** 3, mix = (a, b) => a + ((b ?? a) - a) * e;
      this.camera = { yaw: from.yaw + turn * e, pitch: mix(from.pitch, to.pitch), distance: mix(from.distance, to.distance), target: from.target.map((v, i) => mix(v, to.target?.[i])) };
      this.draw();
      if (t < 1) this.flight = requestAnimationFrame(step);
    };
    this.flight = requestAnimationFrame(step);
  }

  orbit(across, down) {
    cancelAnimationFrame(this.flight);
    this.camera.yaw += across * 0.008;
    this.camera.pitch = clamp(this.camera.pitch + down * 0.006, tilt);
    this.draw();
  }

  zoom(by) {
    cancelAnimationFrame(this.flight);
    this.camera.distance = clamp(this.camera.distance * by, reach);
    this.draw();
  }
}
