// OOP Shop: the record on the wall as a real 3D scene (three.js, shipped in three-bundle.js).
// A glossy vinyl with grooves and an anisotropic light streak, a printed label, a sleeve with
// thickness and a metal tonearm, lit by a reflective room and casting soft shadows on the wall.
// If WebGL is not available the page keeps the 2D record, so nothing breaks.
import * as THREE from './three-bundle.js';

const reduce = matchMedia('(prefers-reduced-motion: reduce)').matches;

function webglOK() {
  try { const c = document.createElement('canvas'); return !!(c.getContext('webgl2') || c.getContext('webgl')); }
  catch (e) { return false; }
}

const DISCS = {
  black:  { base: '#0f1013', tint: [255, 255, 255] },
  blush:  { base: '#8f3a55', tint: [255, 220, 230] },
  denim:  { base: '#2c4a74', tint: [220, 232, 255] },
  marble: { base: null,      tint: [255, 235, 245] }
};

// ------------------------------------------------------------------ textures (drawn on canvases)
function canvas(size) { const c = document.createElement('canvas'); c.width = c.height = size; return c; }

function arcText(g, text, cx, cy, r, size, color) {
  g.save();
  g.font = `700 ${size}px ui-monospace, Menlo, Consolas, monospace`;
  g.fillStyle = color; g.textAlign = 'center'; g.textBaseline = 'middle';
  const step = (Math.PI * 2) / text.length;
  for (let i = 0; i < text.length; i++) {
    const a = -Math.PI / 2 + i * step;
    g.save(); g.translate(cx + r * Math.cos(a), cy + r * Math.sin(a)); g.rotate(a + Math.PI / 2);
    g.fillText(text[i], 0, 0); g.restore();
  }
  g.restore();
}

// Colour of the disc: grooves, gaps between songs, run-out, rim and the printed label.
function discColor(d) {
  const S = 1024, R = S / 2, c = canvas(S), g = c.getContext('2d');
  const spec = DISCS[d.disc] || DISCS.black;
  g.fillStyle = '#08090b'; g.fillRect(0, 0, S, S);
  g.save(); g.beginPath(); g.arc(R, R, R, 0, Math.PI * 2); g.clip();
  if (spec.base) { g.fillStyle = spec.base; g.fillRect(0, 0, S, S); }
  else {
    const cg = g.createConicGradient ? g.createConicGradient(0.7, R, R) : null;
    if (cg) {
      ['#7a2f48', '#2f4b73', '#a8445f', '#1f3352', '#8f3a55', '#2c4a74', '#7a2f48']
        .forEach((col, i, a) => cg.addColorStop(i / (a.length - 1), col));
      g.fillStyle = cg;
    } else g.fillStyle = '#6d3552';
    g.fillRect(0, 0, S, S);
  }
  // fine grooves
  const [tr, tg, tb] = spec.tint;
  for (let r = R * 0.43; r < R * 0.955; r += 1.4) {
    const light = Math.random() < 0.5;
    g.strokeStyle = light ? `rgba(${tr},${tg},${tb},${0.02 + Math.random() * 0.05})` : `rgba(0,0,0,${0.08 + Math.random() * 0.12})`;
    g.lineWidth = 1; g.beginPath(); g.arc(R, R, r, 0, Math.PI * 2); g.stroke();
  }
  // gaps between songs
  for (const f of [0.47, 0.57, 0.68, 0.81]) {
    g.strokeStyle = `rgba(${tr},${tg},${tb},0.09)`; g.lineWidth = 5;
    g.beginPath(); g.arc(R, R, R * f, 0, Math.PI * 2); g.stroke();
  }
  // run-out by the label, with a locking groove
  g.strokeStyle = 'rgba(0,0,0,0.25)'; g.lineWidth = R * 0.08; g.beginPath(); g.arc(R, R, R * 0.385, 0, Math.PI * 2); g.stroke();
  g.strokeStyle = `rgba(${tr},${tg},${tb},0.12)`; g.lineWidth = 2; g.beginPath(); g.arc(R, R, R * 0.40, 0, Math.PI * 2); g.stroke();
  // raised rim
  g.strokeStyle = 'rgba(0,0,0,0.6)'; g.lineWidth = R * 0.03; g.beginPath(); g.arc(R, R, R * 0.97, 0, Math.PI * 2); g.stroke();
  g.strokeStyle = `rgba(${tr},${tg},${tb},0.14)`; g.lineWidth = 3; g.beginPath(); g.arc(R, R, R * 0.985, 0, Math.PI * 2); g.stroke();
  g.restore();

  // label
  const L = R * 0.33;
  g.fillStyle = d.c2; g.beginPath(); g.arc(R, R, L, 0, Math.PI * 2); g.fill();
  g.strokeStyle = 'rgba(0,0,0,0.25)'; g.lineWidth = 4; g.beginPath(); g.arc(R, R, L - 2, 0, Math.PI * 2); g.stroke();
  g.globalAlpha = 0.35; g.strokeStyle = d.c1; g.lineWidth = 2; g.beginPath(); g.arc(R, R, L * 0.74, 0, Math.PI * 2); g.stroke(); g.globalAlpha = 1;
  arcText(g, 'OOP SHOP RECORDS · SIDE A · 33⅓ RPM · STEREO · SECTION 001 · ', R, R, L * 0.86, 15, d.c1);
  g.fillStyle = d.c1; g.textAlign = 'center'; g.textBaseline = 'middle';
  g.font = `700 ${Math.round(L * 0.36)}px "Iowan Old Style", Palatino, Georgia, serif`;
  g.fillText(d.init, R, R - L * 0.33);
  g.font = `700 ${Math.round(L * 0.105)}px ui-monospace, Menlo, Consolas, monospace`;
  const words = d.name.toUpperCase().split(' ');
  const lines = []; let line = '';
  for (const w of words) { if ((line + ' ' + w).trim().length > 14 && line) { lines.push(line); line = w; } else line = (line + ' ' + w).trim(); }
  if (line) lines.push(line);
  lines.slice(0, 3).forEach((ln, i) => g.fillText(ln, R, R + L * 0.27 + i * L * 0.13));
  // side badge and spindle hole
  g.fillStyle = d.c1; g.beginPath(); g.arc(R + L * 0.58, R - L * 0.02, L * 0.1, 0, Math.PI * 2); g.fill();
  g.fillStyle = d.c2; g.font = `700 ${Math.round(L * 0.11)}px ui-monospace, Menlo, monospace`; g.fillText('A', R + L * 0.58, R - L * 0.01);
  g.fillStyle = '#050608'; g.beginPath(); g.arc(R, R, R * 0.024, 0, Math.PI * 2); g.fill();
  return c;
}

// How shiny each part is (green channel = roughness): gaps and rim shine, label is matte paper.
function discRoughness() {
  const S = 1024, R = S / 2, c = canvas(S), g = c.getContext('2d');
  const grey = v => { const n = Math.round(v * 255); return `rgb(${n},${n},${n})`; };
  g.fillStyle = grey(0.5); g.fillRect(0, 0, S, S);
  for (let r = R * 0.43; r < R * 0.955; r += 1.4) {
    g.strokeStyle = grey(0.28 + Math.random() * 0.14); g.lineWidth = 1; g.beginPath(); g.arc(R, R, r, 0, Math.PI * 2); g.stroke();
  }
  for (const f of [0.47, 0.57, 0.68, 0.81]) { g.strokeStyle = grey(0.12); g.lineWidth = 5; g.beginPath(); g.arc(R, R, R * f, 0, Math.PI * 2); g.stroke(); }
  g.strokeStyle = grey(0.18); g.lineWidth = R * 0.09; g.beginPath(); g.arc(R, R, R * 0.385, 0, Math.PI * 2); g.stroke();
  g.strokeStyle = grey(0.2); g.lineWidth = R * 0.04; g.beginPath(); g.arc(R, R, R * 0.975, 0, Math.PI * 2); g.stroke();
  g.fillStyle = grey(0.78); g.beginPath(); g.arc(R, R, R * 0.33, 0, Math.PI * 2); g.fill();
  return c;
}

// Grooves run in circles, so light stretches across them: the classic vinyl light streak.
function discAnisotropy() {
  const S = 512, c = canvas(S), g = c.getContext('2d'), img = g.createImageData(S, S), h = S / 2;
  for (let y = 0; y < S; y++) {
    for (let x = 0; x < S; x++) {
      const dx = x - h, dy = y - h, len = Math.hypot(dx, dy) || 1, r = len / h, i = (y * S + x) * 4;
      img.data[i] = (dy / len * 0.5 + 0.5) * 255;      // tangent direction (around the disc)
      img.data[i + 1] = (dx / len * 0.5 + 0.5) * 255;
      img.data[i + 2] = r > 0.42 && r < 0.96 ? 255 : 0; // only in the grooves
      img.data[i + 3] = 255;
    }
  }
  g.putImageData(img, 0, 0);
  return c;
}

function sleeveFront(d) {
  const S = 1024, c = canvas(S), g = c.getContext('2d');
  g.fillStyle = d.c1; g.fillRect(0, 0, S, S);
  g.fillStyle = d.c2; g.strokeStyle = d.c2;
  if (d.art === 0) {
    g.lineWidth = 5;
    for (let r = 30; r < S * 1.4; r += 32) { g.beginPath(); g.arc(S * 0.3, S * 0.7, r, 0, Math.PI * 2); g.stroke(); }
  } else if (d.art === 1) {
    g.lineWidth = 9;
    for (let k = -S; k < S * 2; k += 46) { g.beginPath(); g.moveTo(k, 0); g.lineTo(k + S, S); g.stroke(); }
  } else if (d.art === 2) {
    for (let y = 16; y < S; y += 34) for (let x = 16; x < S; x += 34) { g.beginPath(); g.arc(x, y, 5.5, 0, Math.PI * 2); g.fill(); }
  } else {
    g.beginPath(); g.moveTo(0, S * 0.84); g.lineTo(S, S * 0.46); g.lineTo(S, S); g.lineTo(0, S); g.closePath(); g.fill();
  }
  // paper grain
  for (let i = 0; i < 9000; i++) {
    g.fillStyle = Math.random() < 0.5 ? 'rgba(255,255,255,0.05)' : 'rgba(0,0,0,0.05)';
    g.fillRect(Math.random() * S, Math.random() * S, 2, 2);
  }
  // ring wear from the record inside
  g.strokeStyle = 'rgba(255,255,255,0.13)'; g.lineWidth = 9; g.beginPath(); g.arc(S / 2, S / 2, S * 0.455, 0, Math.PI * 2); g.stroke();
  g.strokeStyle = 'rgba(0,0,0,0.08)'; g.lineWidth = 6; g.beginPath(); g.arc(S / 2, S / 2, S * 0.47, 0, Math.PI * 2); g.stroke();
  g.strokeStyle = 'rgba(255,255,255,0.08)'; g.lineWidth = 6; g.beginPath(); g.arc(S / 2, S / 2, S * 0.12, 0, Math.PI * 2); g.stroke();
  // big initials, name, number
  g.fillStyle = d.fg; g.textBaseline = 'alphabetic';
  g.shadowColor = 'rgba(0,0,0,0.25)'; g.shadowOffsetY = 6;
  g.font = '700 400px "Iowan Old Style", Palatino, Georgia, serif'; g.textAlign = 'left'; g.fillText(d.init, 48, S - 52);
  g.shadowColor = 'transparent';
  g.font = '700 36px ui-monospace, Menlo, Consolas, monospace';
  g.globalAlpha = 0.92; g.fillText(d.name.toUpperCase(), 50, 80);
  g.textAlign = 'right'; g.fillText('NO. ' + d.no, S - 46, S - 50); g.globalAlpha = 1;
  // sticker
  g.save(); g.translate(S - 120, 140); g.rotate(0.21);
  const sg = g.createRadialGradient(-20, -25, 10, 0, 0, 80); sg.addColorStop(0, '#fff8fa'); sg.addColorStop(1, '#f3c1cc');
  g.shadowColor = 'rgba(0,0,0,0.35)'; g.shadowBlur = 14; g.shadowOffsetY = 5;
  g.fillStyle = sg; g.beginPath(); g.arc(0, 0, 78, 0, Math.PI * 2); g.fill(); g.shadowColor = 'transparent';
  g.fillStyle = '#14213d'; g.textAlign = 'center'; g.textBaseline = 'middle';
  g.font = '700 60px "Iowan Old Style", Georgia, serif'; g.fillText('$1', 0, -14);
  g.font = '700 19px ui-monospace, Menlo, monospace'; g.fillText('OOP SHOP', 0, 34);
  g.restore();
  // darker opening edge on the right
  const eg = g.createLinearGradient(S - 60, 0, S, 0); eg.addColorStop(0, 'rgba(0,0,0,0)'); eg.addColorStop(1, 'rgba(0,0,0,0.35)');
  g.fillStyle = eg; g.fillRect(S - 60, 0, 60, S);
  return c;
}

// ------------------------------------------------------------------ the scene
const V = {
  ready: false,
  attach() {}, play() { return Promise.resolve(true); }, pause() {}, reset() {}
};
window.Vinyl3D = V;

if (webglOK()) {
  try { init(); } catch (e) { console.warn('3D records unavailable, using 2D', e); }
}

function init() {
  const renderer = new THREE.WebGLRenderer({ antialias: true, alpha: true, powerPreference: 'high-performance' });
  renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 2));
  renderer.toneMapping = THREE.ACESFilmicToneMapping;
  renderer.toneMappingExposure = 1.05;
  renderer.shadowMap.enabled = true;
  renderer.shadowMap.type = THREE.PCFShadowMap;
  const el = renderer.domElement;
  el.className = 'deck3d';
  el.setAttribute('aria-hidden', 'true');

  const scene = new THREE.Scene();
  const pmrem = new THREE.PMREMGenerator(renderer);
  scene.environment = pmrem.fromScene(new THREE.RoomEnvironment(), 0.04).texture;
  scene.environmentIntensity = 0.75;

  const camera = new THREE.PerspectiveCamera(20, 2, 0.1, 80);
  const key = new THREE.DirectionalLight(0xfff4ec, 2.2);
  key.position.set(-3, 4, 6); key.castShadow = true;
  key.shadow.mapSize.set(1024, 1024);
  Object.assign(key.shadow.camera, { left: -3.5, right: 3.5, top: 3, bottom: -3, near: 0.5, far: 20 });
  key.shadow.bias = -0.0008; key.shadow.radius = 5;
  scene.add(key);
  const rim = new THREE.DirectionalLight(0xf3c1cc, 0.8); rim.position.set(4, -1, 3); scene.add(rim);

  const wall = new THREE.Mesh(new THREE.PlaneGeometry(14, 9), new THREE.ShadowMaterial({ opacity: 0.38 }));
  wall.position.z = -0.25; wall.receiveShadow = true; scene.add(wall);

  const rig = new THREE.Group(); scene.add(rig);         // whole display, tilts with the mouse
  const record = new THREE.Group(); rig.add(record);     // sleeve + vinyl, moves when records swap
  record.position.x = -0.95;

  const maxAniso = renderer.capabilities.getMaxAnisotropy();
  const tex = (cnv, srgb) => {
    const t = new THREE.CanvasTexture(cnv);
    t.anisotropy = maxAniso;
    t.colorSpace = srgb ? THREE.SRGBColorSpace : THREE.NoColorSpace;
    return t;
  };

  // vinyl: glossy face, thin black edge, plain back
  const RAD = 0.95;
  const discGroup = new THREE.Group(); discGroup.position.z = -0.035; record.add(discGroup);
  const spin = new THREE.Group(); discGroup.add(spin);
  const faceMat = new THREE.MeshPhysicalMaterial({
    color: 0xffffff, roughness: 1, metalness: 0, clearcoat: 1, clearcoatRoughness: 0.14,
    roughnessMap: tex(discRoughness(), false), anisotropy: 1, anisotropyMap: tex(discAnisotropy(), false),
    transparent: true
  });
  const face = new THREE.Mesh(new THREE.CircleGeometry(RAD, 160), faceMat);
  face.position.z = 0.007; face.castShadow = true; spin.add(face);
  const edgeMat = new THREE.MeshPhysicalMaterial({ color: 0x0b0c0e, roughness: 0.25, clearcoat: 1, transparent: true });
  const edge = new THREE.Mesh(new THREE.CylinderGeometry(RAD, RAD, 0.014, 160, 1, true), edgeMat);
  edge.rotation.x = Math.PI / 2; edge.castShadow = true; spin.add(edge);
  const back = new THREE.Mesh(new THREE.CircleGeometry(RAD, 96), edgeMat);
  back.rotation.y = Math.PI; back.position.z = -0.007; spin.add(back);

  // sleeve: thin card with a printed front and glossy coating
  const frontMat = new THREE.MeshPhysicalMaterial({ color: 0xffffff, roughness: 0.55, clearcoat: 0.35, clearcoatRoughness: 0.35, transparent: true });
  const sideMat = new THREE.MeshStandardMaterial({ color: 0x1f3352, roughness: 0.7, transparent: true });
  const sleeve = new THREE.Mesh(new THREE.BoxGeometry(2.0, 2.0, 0.03), [sideMat, sideMat, sideMat, sideMat, frontMat, sideMat]);
  sleeve.castShadow = true; record.add(sleeve);

  // tonearm: chrome base, curved tube, headshell, counterweight
  const metal = new THREE.MeshPhysicalMaterial({ color: 0xdfe4ee, metalness: 1, roughness: 0.22 });
  const dark = new THREE.MeshPhysicalMaterial({ color: 0x1b2233, metalness: 0.3, roughness: 0.35, clearcoat: 0.6 });
  const arm = new THREE.Group(); arm.position.set(1.62, 0.98, 0.09); rig.add(arm);
  const base = new THREE.Mesh(new THREE.CylinderGeometry(0.17, 0.19, 0.09, 48), metal);
  base.rotation.x = Math.PI / 2; base.castShadow = true; arm.add(base);
  const cap = new THREE.Mesh(new THREE.CylinderGeometry(0.07, 0.07, 0.12, 32), dark);
  cap.rotation.x = Math.PI / 2; cap.position.z = 0.04; arm.add(cap);
  const swing = new THREE.Group(); arm.add(swing);
  const path = new THREE.CatmullRomCurve3([
    new THREE.Vector3(0, 0, 0.08), new THREE.Vector3(-0.08, -0.45, 0.09),
    new THREE.Vector3(-0.42, -1.05, 0.09), new THREE.Vector3(-0.72, -1.22, 0.08)]);
  const tube = new THREE.Mesh(new THREE.TubeGeometry(path, 64, 0.025, 16, false), metal);
  tube.castShadow = true; swing.add(tube);
  const head = new THREE.Mesh(new THREE.BoxGeometry(0.13, 0.24, 0.05), dark);
  head.position.set(-0.78, -1.3, 0.07); head.rotation.z = 0.95; head.castShadow = true; swing.add(head);
  const weight = new THREE.Mesh(new THREE.CylinderGeometry(0.09, 0.09, 0.16, 32), dark);
  weight.position.set(0.04, 0.26, 0.08); weight.castShadow = true; swing.add(weight);
  const ARM_REST = 0.5, ARM_PLAY = 0;
  swing.rotation.z = ARM_REST;

  // --------------------------------------------------------- animation state
  const st = { slide: 0, rate: 0, arm: ARM_REST, ry: 0, op: 1 };
  const SLIDE_OUT = 1.18;
  const tweens = new Map();
  const easeOut = t => 1 - Math.pow(1 - t, 3);
  const easeInOut = t => (t < 0.5 ? 4 * t * t * t : 1 - Math.pow(-2 * t + 2, 3) / 2);
  const easeIn = t => t * t * t;
  function tween(key, to, dur, ease) {
    const prev = tweens.get(key); if (prev) prev.done(false);
    if (reduce || !dur) { st[key] = to; wake(); return Promise.resolve(true); }
    return new Promise(res => {
      tweens.set(key, { from: st[key], to, t0: performance.now(), dur, ease: ease || easeInOut, done: ok => { tweens.delete(key); res(ok); } });
      wake();
    });
  }
  const wait = ms => new Promise(r => setTimeout(r, reduce ? 0 : ms));

  // ------------------------------------------------------------ render loop
  let host = null, running = false, visible = true, angle = 0, last = 0;
  const tilt = { x: 0, y: 0, tx: 0, ty: 0 };

  function resize() {
    if (!host) return;
    const w = host.clientWidth, h = host.clientHeight;
    if (!w || !h) return;
    renderer.setSize(w, h, false);
    camera.aspect = w / h;
    const t = Math.tan(THREE.MathUtils.degToRad(camera.fov / 2));
    const dist = Math.max(1.3 / t, 2.0 / (t * camera.aspect));
    camera.position.set(0.05, 0.15, dist);
    camera.lookAt(0.05, 0, 0);
    camera.updateProjectionMatrix();
  }

  function frame(now) {
    if (!running) return;
    const dt = Math.min(0.05, (now - (last || now)) / 1000); last = now;
    for (const [k, tw] of tweens) {
      const p = Math.min(1, (now - tw.t0) / tw.dur);
      st[k] = tw.from + (tw.to - tw.from) * tw.ease(p);
      if (p >= 1) tw.done(true);
    }
    angle -= dt * st.rate * (Math.PI * 2 / 1.8);
    spin.rotation.z = angle;
    discGroup.position.x = st.slide * SLIDE_OUT;
    swing.rotation.z = st.arm;
    record.position.y = st.ry;
    faceMat.opacity = edgeMat.opacity = frontMat.opacity = sideMat.opacity = st.op;
    tilt.x += (tilt.tx - tilt.x) * Math.min(1, dt * 6);
    tilt.y += (tilt.ty - tilt.y) * Math.min(1, dt * 6);
    rig.rotation.y = -0.07 + tilt.x;
    rig.rotation.x = 0.03 + tilt.y;
    renderer.render(scene, camera);
    const moving = tweens.size || st.rate > 0.001 || Math.abs(tilt.tx - tilt.x) > 0.0005 || Math.abs(tilt.ty - tilt.y) > 0.0005;
    if (moving && visible && !document.hidden) requestAnimationFrame(frame);
    else { running = false; last = 0; }
  }
  function wake() { if (!running && host) { running = true; last = 0; requestAnimationFrame(frame); } }

  new IntersectionObserver(es => { visible = es[0].isIntersecting; if (visible) wake(); }).observe(el);
  document.addEventListener('visibilitychange', () => { if (!document.hidden) wake(); });
  addEventListener('resize', () => { resize(); wake(); });
  if (!reduce) {
    addEventListener('pointermove', e => {
      if (!host) return;
      const r = host.getBoundingClientRect();
      if (e.clientY < r.top - 200 || e.clientY > r.bottom + 200) { tilt.tx = tilt.ty = 0; wake(); return; }
      // clamp: a mouse far from the record only tilts it a little, so the vinyl never turns away
      const clamp = v => Math.max(-0.5, Math.min(0.5, v));
      tilt.tx = clamp((e.clientX - r.left) / r.width - 0.5) * 0.1;
      tilt.ty = clamp((e.clientY - r.top) / r.height - 0.5) * 0.06;
      wake();
    }, { passive: true });
    // mouse leaves the window: settle back to straight
    document.addEventListener('pointerout', e => { if (!e.relatedTarget) { tilt.tx = tilt.ty = 0; wake(); } });
    addEventListener('blur', () => { tilt.tx = tilt.ty = 0; wake(); });
  }

  // ------------------------------------------------------------ public API (used by shop.js)
  let token = 0, loaded = false, paused = false, armTimer = 0;
  const textures = [];
  function apply(d) {
    textures.splice(0).forEach(t => t.dispose());
    const m = tex(discColor(d), true), s = tex(sleeveFront(d), true);
    textures.push(m, s);
    faceMat.map = m; faceMat.needsUpdate = true;
    frontMat.map = s; frontMat.needsUpdate = true;
    sideMat.color.set(d.c1);
  }
  function dropArm(my, delay) {
    clearTimeout(armTimer);
    armTimer = setTimeout(() => { if (my === token && !paused) tween('arm', ARM_PLAY, 650, easeOut); }, reduce ? 0 : delay);
  }

  V.attach = wrap => { host = wrap; wrap.appendChild(el); resize(); wake(); };
  V.reset = () => { token++; loaded = false; paused = false; clearTimeout(armTimer); Object.assign(st, { slide: 0, rate: 0, arm: ARM_REST, ry: 0, op: 1 }); };
  V.play = async (d, opts) => {
    const my = ++token;
    paused = false;
    if (loaded) {
      clearTimeout(armTimer);
      tween('rate', 0, 450, easeOut);
      await Promise.all([tween('arm', ARM_REST, 380), tween('slide', 0, 480)]);
      if (my !== token) return false;
      await Promise.all([tween('ry', -0.35, 240, easeIn), tween('op', 0, 240, easeIn)]);
      if (my !== token) return false;
    }
    apply(d);
    if (opts && opts.onSwap) opts.onSwap();
    st.ry = 0.45; st.op = 0;
    const springy = t => { const c = 1.6; return 1 + (c + 1) * Math.pow(t - 1, 3) + c * Math.pow(t - 1, 2); };
    await Promise.all([tween('ry', 0, loaded ? 560 : 680, springy), tween('op', 1, 320, easeOut)]);
    if (my !== token) return false;
    loaded = true;
    tween('slide', 1, 780, easeOut);
    tween('rate', reduce ? 0 : 1, 900, easeInOut);
    dropArm(my, 420);
    return true;
  };
  V.pause = p => {
    paused = p;
    if (p) { clearTimeout(armTimer); tween('rate', 0, 600, easeOut); tween('arm', ARM_REST, 450); }
    else { tween('rate', reduce ? 0 : 1, 700); dropArm(token, 150); }
  };

  V.ready = true;
  window.dispatchEvent(new Event('vinyl3d-ready'));
}
