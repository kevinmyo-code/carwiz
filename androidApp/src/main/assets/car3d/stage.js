import { CarView } from './car-view.js';

const app = window.OttoCar;
const FINGER = 24;
const resting = { yaw: -0.6, pitch: 0.16, fill: 1.05 };
const driverSide = -Math.PI / 2;
const sweep = { pass: 1800, easing: 'cubic-bezier(0.4, 0, 0.2, 1)', from: 0.05, to: 0.95, still: 0.5, tint: 0.62, turn: 0.9 };
const outward = {
  'front-left': [0, 0, -1], 'front-right': [0, 0, 1], 'rear-left': [0, 0, -1], 'rear-right': [0, 0, 1], hood: [0, 1, 0], windshield: [0.6, 0.8, 0],
  'headlight-left': [1, 0, 0], 'headlight-right': [1, 0, 0], 'tail-left': [-1, 0, 0], 'tail-right': [-1, 0, 0],
};
let car, parts = [], read;

function partOf(id) {
  const box = car.boxOf(id);
  if (!box) throw Error(`the car has no ${id}`);
  const out = outward[id], from = box.min.toArray(), to = box.max.toArray();
  const at = out.map((way, i) => (from[i] + to[i]) / 2 + (Math.abs(way) === 1 ? way * (to[i] - from[i]) / 2 : 0));
  return { id, at, out, dot: document.getElementById('dots').appendChild(document.createElement('i')) };
}

function place() {
  for (const part of parts) {
    const spot = car.project(part.at), toward = car.eye.position.toArray().map((v, i) => v - part.at[i]);
    const facing = toward.reduce((sum, v, i) => sum + v * part.out[i], 0) / Math.hypot(...toward);
    part.dot.hidden = facing < 0.12 || !spot.seen;
    part.dot.style.transform = `translate(${spot.x}px,${spot.y}px)`;
  }
}

function nearestDot(x, y) {
  const near = parts.filter(part => !part.dot.hidden).map(part => {
    const spot = car.project(part.at);
    return { part, off: Math.hypot(spot.x - x, spot.y - y) };
  }).filter(({ off }) => off < FINGER);
  return near.sort((a, b) => a.off - b.off)[0]?.part;
}

function choose(part) {
  for (const other of parts) other.dot.classList.toggle('chosen', other === part);
  car.glow(part?.id);
  if (!part) return;
  const [x, y, z] = part.out, facing = y > 0.5 ? 0 : Math.atan2(z, x), turned = car.camera.yaw - facing;
  const near = Math.atan2(Math.sin(turned), Math.cos(turned));
  car.flyTo({ yaw: facing + Math.max(-0.6, Math.min(0.6, near)), pitch: y > 0.5 ? 0.6 : 0.18, distance: 5.5, target: part.at });
}

const middle = () => car.middle.toArray();
const atRest = () => ({ pitch: resting.pitch, target: middle(), distance: car.distanceToFit(car.size.x, car.size.y, resting.fill) });

window.sweep = colour => {
  document.body.classList.add('sweeping');
  read = { canvas: document.getElementById('read'), colour };
  const side = { pitch: 0.06, target: middle(), yaw: driverSide, distance: car.distanceToFit(car.size.x, car.size.y, sweep.to) };
  Object.assign(car.camera, side, { yaw: side.yaw + sweep.turn });
  car.flyTo(side);
  const bar = document.getElementById('bar'), until = place => `inset(0 ${(1 - place) * 100}% 0 0)`, percent = place => `${place * 100}%`;
  bar.style.background = colour;
  const still = matchMedia('(prefers-reduced-motion: reduce)').matches, [from, to] = still ? [sweep.still, sweep.still] : [sweep.from, sweep.to];
  const timing = { duration: sweep.pass, easing: sweep.easing, direction: 'alternate', iterations: Infinity };
  read.canvas.animate({ clipPath: [until(from), until(to)] }, timing);
  bar.animate({ left: [percent(from), percent(to)] }, timing);
};
window.rest = () => { Object.assign(car.camera, atRest(), { yaw: resting.yaw }); car.draw(); };
window.paint = colour => car.paint(colour);
window.turn = (across, down) => car.orbit(across, down);
window.zoom = by => car.zoom(1 / by);
window.tap = (x, y) => { const id = nearestDot(x, y)?.id ?? car.pick(x, y); if (id in outward) window.choose(id); };
window.choose = id => { choose(parts.find(part => part.id === id)); app.tapped(id); };
window.leave = () => { choose(null); car.flyTo(atRest()); };
window.markDue = ids => { for (const part of parts) part.dot.classList.toggle('due', ids.includes(part.id)); };

function tint({ canvas, colour }) {
  const from = car.canvas, pen = canvas.getContext('2d');
  if (canvas.width !== from.width || canvas.height !== from.height) { canvas.width = from.width; canvas.height = from.height; }
  pen.globalCompositeOperation = 'copy'; pen.globalAlpha = 1; pen.drawImage(from, 0, 0);
  pen.globalCompositeOperation = 'source-atop'; pen.globalAlpha = sweep.tint; pen.fillStyle = colour; pen.fillRect(0, 0, canvas.width, canvas.height);
}

try {
  const answer = await fetch('car.glb');
  if (!answer.ok) throw Error(`car.glb answered ${answer.status}`);
  car = new CarView(document.getElementById('car'));
  await car.show(await answer.arrayBuffer());
  parts = Object.keys(outward).map(partOf);
  let told = false;
  car.onframe = () => { place(); if (read) tint(read); if (!told) { told = true; app.ready(); } };
  car.onlost = () => app.failed('the graphics context was lost');
  window.rest();
} catch (error) {
  app.failed(String(error.message ?? error));
}
