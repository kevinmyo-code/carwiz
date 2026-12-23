import { CarView } from './car-view.js';

const app = window.OttoCar;
const whole = { pitch: 0.16, distance: 8, target: [0, 0.8, 0] };
const sides = { front: 0, driver: -Math.PI / 2, back: Math.PI, passenger: Math.PI / 2 };
const resting = { yaw: -0.6, fill: 0.95 };
const FINGER = 24;
const halfLength = 2.7, halfWidth = 0.95, halfHeight = 1.05;
const sweep = { pass: 1800, easing: 'cubic-bezier(0.4, 0, 0.2, 1)', from: 0.05, to: 0.95, still: 0.5, tint: 0.62, turn: 0.9 };
let car, parts = [], read;

async function get(path) {
  const answer = await fetch(path);
  if (!answer.ok) throw Error(`${path} answered ${answer.status}`);
  return answer;
}

function place(matrices) {
  for (const part of parts) {
    const spot = car.project(matrices, part.at), toward = matrices.eye.map((v, i) => v - part.at[i]);
    const facing = toward.reduce((sum, v, i) => sum + v * part.out[i], 0) / Math.hypot(...toward);
    part.dot.hidden = facing < 0.12 || spot.x < 0 || spot.x > matrices.w || spot.y < 0 || spot.y > matrices.h;
    part.dot.style.transform = `translate(${spot.x}px,${spot.y}px)`;
  }
}

function nearestDot(x, y) {
  const matrices = car.matrices();
  return nearest(parts.filter(part => !part.dot.hidden).map(part => {
    const spot = car.project(matrices, part.at);
    return [Math.hypot(spot.x - x, spot.y - y) / FINGER, part];
  }));
}

function nearestOnBody(hit) {
  if (!hit) return undefined;
  return nearest(parts.filter(part => !part.dot.hidden).flatMap(part => {
    const to = part.at.map((v, i) => v - hit.eye[i]), along = to.reduce((sum, v, i) => sum + v * hit.toward[i], 0);
    return along < hit.along + 0.5 ? [[Math.hypot(...to.map((v, i) => v - along * hit.toward[i])) / part.reach, part]] : [];
  }));
}

function nearest(scored) {
  return scored.filter(([off]) => off < 1).sort((a, b) => a[0] - b[0])[0]?.[1];
}

function choose(part) {
  for (const other of parts) other.dot.classList.toggle('chosen', other === part);
  if (!part) return;
  const [x, y, z] = part.out, facing = Math.atan2(z, x), turned = car.camera.yaw - facing;
  const near = Math.atan2(Math.sin(turned), Math.cos(turned));
  car.flyTo({ yaw: facing + Math.max(-0.6, Math.min(0.6, near)), pitch: y > 0.5 ? 0.6 : 0.18, distance: 4.6, target: part.at });
}

window.look = side => { choose(null); car?.flyTo({ ...whole, yaw: sides[side] }); };
window.sweep = colour => {
  document.body.classList.add('sweeping');
  read = { canvas: document.getElementById('read'), colour };
  const { fx, fy } = car.matrices(), distance = Math.max(halfLength * fx, halfHeight * fy) / sweep.to + halfWidth;
  const side = { ...whole, pitch: 0.06, target: [0, 0.9, 0], distance, yaw: sides.driver };
  Object.assign(car.camera, side, { yaw: side.yaw + sweep.turn });
  car.flyTo(side);
  const bar = document.getElementById('bar'), until = place => `inset(0 ${(1 - place) * 100}% 0 0)`, percent = place => `${place * 100}%`;
  bar.style.background = colour;
  const still = matchMedia('(prefers-reduced-motion: reduce)').matches, [from, to] = still ? [sweep.still, sweep.still] : [sweep.from, sweep.to];
  const timing = { duration: sweep.pass, easing: sweep.easing, direction: 'alternate', iterations: Infinity };
  read.canvas.animate({ clipPath: [until(from), until(to)] }, timing);
  bar.animate({ left: [percent(from), percent(to)] }, timing);
};
window.rest = () => {
  document.body.classList.add('resting');
  Object.assign(car.camera, whole, { yaw: resting.yaw, distance: halfLength * car.matrices().fx / resting.fill + halfWidth });
  car.draw();
};
window.turn = across => car?.orbit(across, 0);
window.markDue = ids => { for (const part of parts) part.dot.classList.toggle('due', ids.includes(part.id)); };

function tint({ canvas, colour }) {
  const from = car.canvas, pen = canvas.getContext('2d');
  if (canvas.width !== from.width || canvas.height !== from.height) { canvas.width = from.width; canvas.height = from.height; }
  pen.globalCompositeOperation = 'copy'; pen.globalAlpha = 1; pen.drawImage(from, 0, 0);
  pen.globalCompositeOperation = 'source-atop'; pen.globalAlpha = sweep.tint; pen.fillStyle = colour; pen.fillRect(0, 0, canvas.width, canvas.height);
}

try {
  const about = await (await get('car.json')).json(), bytes = await (await get('car.bin')).arrayBuffer();
  if (bytes.byteLength !== about.count * 16) throw Error('car.bin is the wrong size');
  car = new CarView(document.getElementById('car'), bytes, about, [halfLength, halfWidth]);
  Object.assign(car.camera, whole);
  parts = about.parts.map(part => ({ ...part, dot: document.getElementById('dots').appendChild(document.createElement('i')) }));
  let told = false;
  car.onframe = matrices => { place(matrices); if (read) tint(read); if (car.sorted && !told) { told = true; app.ready(); } };
  car.ontap = (hit, x, y) => { const part = nearestDot(x, y) ?? nearestOnBody(hit); choose(part); app.tapped(part?.id ?? ''); };
  car.onlost = () => app.failed('the graphics context was lost');
} catch (error) {
  app.failed(String(error.message ?? error));
}
