const FixiSounds = (() => {
  let ctx = null;

  function enabled() {
    return localStorage.getItem('fixi_sound') !== 'off';
  }

  function setEnabled(on) {
    localStorage.setItem('fixi_sound', on ? 'on' : 'off');
  }

  function ensure() {
    if (!ctx) ctx = new (window.AudioContext || window.webkitAudioContext)();
    if (ctx.state === 'suspended') ctx.resume();
    return ctx;
  }

  function tone(freq, dur, type = 'sine', gain = 0.04) {
    if (!enabled()) return;
    try {
      const c = ensure();
      const o = c.createOscillator();
      const g = c.createGain();
      o.type = type;
      o.frequency.value = freq;
      g.gain.value = gain;
      o.connect(g); g.connect(c.destination);
      o.start();
      g.gain.exponentialRampToValueAtTime(0.001, c.currentTime + dur);
      o.stop(c.currentTime + dur);
    } catch (_) { /* ignore */ }
  }

  function success() { tone(660, 0.12); setTimeout(() => tone(880, 0.14), 90); }
  function error() { tone(220, 0.18, 'triangle', 0.05); }
  function click() { tone(520, 0.05, 'square', 0.02); }
  function notify() { tone(740, 0.1); }

  const api = { enabled, setEnabled, success, error, click, notify };
  window.FixiSounds = api;
  return api;
})();
