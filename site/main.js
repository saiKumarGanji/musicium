// Musify — the one live thing: the app's file-classification rules, run on a
// name the visitor types. The rules mirror AudioClassifier.kt on the device.

document.documentElement.classList.add('js');

/* ---------- the classifier ---------- */

const RECORDING_DIR_HINTS = [
  'record', 'call rec', 'voice rec', 'recorder',
  'whatsapp', 'telegram', 'signal', 'voice notes', 'voicemail',
];
const RECORDING_TITLE_PREFIX = ['rec', 'voice', 'call_', 'call-', 'ptt-', 'aud-', 'voice note'];
const TIMESTAMP_NAME = /^\d{8}_\d{6}.*/;
const TONE_NAME = /(ringtone|notification|alarm|alert)/;

function classify(rawName) {
  const name = String(rawName || '').trim();
  if (!name) return null;

  const path = name.toLowerCase().replace(/\\/g, '/');
  const title = path.split('/').pop().replace(/\.[a-z0-9]+$/, '').trim();

  if (TONE_NAME.test(title)) {
    return { kind: 'Tone', why: 'A ringtone, notification or alarm by name — the phone flags these too.' };
  }
  const dirHit = RECORDING_DIR_HINTS.find((hint) => path.includes(hint));
  if (dirHit) {
    return { kind: 'Recording', why: `The path mentions “${dirHit}”, which the app reads as a recording folder.` };
  }
  const prefixHit = RECORDING_TITLE_PREFIX.find((prefix) => title.startsWith(prefix));
  if (prefixHit) {
    return { kind: 'Recording', why: `Starts with “${prefixHit}”, which the app reads as a voice note.` };
  }
  if (TIMESTAMP_NAME.test(title)) {
    return { kind: 'Recording', why: 'A name like 20261108_221045 is how phone recorders date their files.' };
  }
  return { kind: 'Song', why: 'No recording or tone hints in the name, so it stays in Songs.' };
}

/* ---------- wire the form ---------- */

const form = document.getElementById('classifier');
const input = document.getElementById('filename');
const result = document.getElementById('result');
const kindEl = result ? result.querySelector('[data-kind]') : null;
const whyEl = result ? result.querySelector('[data-why]') : null;

function render() {
  const hit = classify(input.value);
  if (!hit) {
    kindEl.textContent = '—';
    whyEl.textContent = 'Type a name to see where it lands.';
    result.dataset.tone = '';
    return;
  }
  kindEl.textContent = hit.kind;
  whyEl.textContent = hit.why;
  result.dataset.tone = hit.kind.toLowerCase();
}

if (form && input && kindEl && whyEl) {
  input.addEventListener('input', render);
  form.addEventListener('submit', (event) => event.preventDefault());
  form.querySelectorAll('.examples button').forEach((button) => {
    button.addEventListener('click', () => {
      input.value = button.dataset.name;
      render();
      input.focus();
    });
  });
  render();
}

/* ---------- the fixed bar ---------- */

const bar = document.querySelector('.topbar');
if (bar) {
  let ticking = false;
  const sync = () => {
    ticking = false;
    bar.classList.toggle('is-stuck', window.scrollY > 24);
  };
  window.addEventListener('scroll', () => {
    if (ticking) return;
    ticking = true;
    requestAnimationFrame(sync);
  }, { passive: true });
  sync();
}

/* ---------- entrance ---------- */

const targets = document.querySelectorAll('.rise');
if ('IntersectionObserver' in window) {
  const observer = new IntersectionObserver((entries) => {
    entries.forEach((entry) => {
      if (!entry.isIntersecting) return;
      entry.target.classList.add('is-in');
      observer.unobserve(entry.target);
    });
  }, { rootMargin: '0px 0px -12% 0px', threshold: 0.08 });

  targets.forEach((el, index) => {
    el.style.transitionDelay = `${Math.min(index % 4, 3) * 70}ms`;
    observer.observe(el);
  });
} else {
  targets.forEach((el) => el.classList.add('is-in'));
}
