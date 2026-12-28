import { useEffect, useRef } from "react";

interface Bubble {
  x: number;
  y: number;
  vx: number;
  vy: number;
  r: number;
  hue: number;
  wobblePhase: number;
  wobbleSpeed: number;
  wobbleAmp: number;
  age: number;
  maxAge: number;
  alpha: number;
}

interface Droplet {
  x: number;
  y: number;
  vx: number;
  vy: number;
  r: number;
  hue: number;
  life: number;
  maxLife: number;
}

interface PopRing {
  x: number;
  y: number;
  r: number;
  maxR: number;
  hue: number;
  life: number;
  maxLife: number;
}

const TARGET_COUNT = 13;
const MAX_MERGED_RADIUS = 56;
const HUES = [192, 275, 316, 174, 212]; // cyan, violet, magenta, teal, electric blue

function rand(min: number, max: number) {
  return min + Math.random() * (max - min);
}

function createBubble(width: number, height: number, initial = false): Bubble {
  const r = rand(12, 34);
  const angle = rand(0, Math.PI * 2);
  const speed = rand(0.18, 0.52);
  return {
    x: rand(r + 10, Math.max(r + 12, width - r - 10)),
    y: initial ? rand(r + 10, Math.max(r + 12, height - r - 10)) : height + r,
    vx: Math.cos(angle) * speed,
    vy: initial ? Math.sin(angle) * speed - 0.12 : -rand(0.28, 0.65),
    r,
    hue: HUES[Math.floor(Math.random() * HUES.length)],
    wobblePhase: rand(0, Math.PI * 2),
    wobbleSpeed: rand(0.02, 0.045),
    wobbleAmp: rand(0.03, 0.065),
    age: 0,
    maxAge: rand(12, 26),
    alpha: initial ? 1 : 0,
  };
}

function drawBubblePath(
  ctx: CanvasRenderingContext2D,
  b: Bubble,
  time: number,
) {
  const steps = 40;
  ctx.beginPath();
  for (let i = 0; i <= steps; i++) {
    const theta = (i / steps) * Math.PI * 2;
    const deform =
      1 +
      Math.sin(theta * 2 + b.wobblePhase + time * 0.002) * b.wobbleAmp +
      Math.cos(theta * 3 - b.wobblePhase * 1.3 + time * 0.0015) *
        (b.wobbleAmp * 0.6);
    const px = b.x + Math.cos(theta) * b.r * deform;
    const py = b.y + Math.sin(theta) * b.r * deform;
    if (i === 0) ctx.moveTo(px, py);
    else ctx.lineTo(px, py);
  }
  ctx.closePath();
}

function drawBubble(ctx: CanvasRenderingContext2D, b: Bubble, time: number) {
  ctx.save();
  ctx.globalAlpha = Math.max(0, Math.min(1, b.alpha));

  // Iridescent translucent interior
  drawBubblePath(ctx, b, time);
  const fill = ctx.createRadialGradient(
    b.x - b.r * 0.3,
    b.y - b.r * 0.32,
    b.r * 0.08,
    b.x,
    b.y,
    b.r * 1.08,
  );
  fill.addColorStop(0, "rgba(255, 255, 255, 0.06)");
  fill.addColorStop(0.55, "rgba(10, 12, 28, 0.14)");
  fill.addColorStop(0.78, `hsla(${(b.hue + 115) % 360}, 92%, 68%, 0.24)`);
  fill.addColorStop(0.92, `hsla(${b.hue}, 95%, 64%, 0.42)`);
  fill.addColorStop(1, "rgba(255, 255, 255, 0.72)");
  ctx.fillStyle = fill;
  ctx.fill();

  // Crisp glowing soap-film rim
  const rim = ctx.createLinearGradient(
    b.x - b.r,
    b.y - b.r,
    b.x + b.r,
    b.y + b.r,
  );
  rim.addColorStop(0, "rgba(255, 255, 255, 0.85)");
  rim.addColorStop(0.32, `hsla(${b.hue}, 100%, 70%, 0.9)`);
  rim.addColorStop(0.68, `hsla(${(b.hue + 125) % 360}, 95%, 66%, 0.88)`);
  rim.addColorStop(1, `hsla(${(b.hue + 55) % 360}, 100%, 78%, 0.72)`);
  ctx.strokeStyle = rim;
  ctx.lineWidth = Math.max(1.1, b.r * 0.042);
  ctx.stroke();

  // Top-left glossy crescent highlight
  ctx.beginPath();
  ctx.arc(
    b.x - b.r * 0.34,
    b.y - b.r * 0.34,
    b.r * 0.32,
    Math.PI * 1.05,
    Math.PI * 1.62,
  );
  ctx.strokeStyle = "rgba(255, 255, 255, 0.85)";
  ctx.lineWidth = Math.max(1.4, b.r * 0.085);
  ctx.lineCap = "round";
  ctx.stroke();

  // Small crisp dot specular highlight
  ctx.beginPath();
  ctx.arc(
    b.x - b.r * 0.16,
    b.y - b.r * 0.56,
    Math.max(1.1, b.r * 0.06),
    0,
    Math.PI * 2,
  );
  ctx.fillStyle = "rgba(255, 255, 255, 0.92)";
  ctx.fill();

  // Soft bottom-right internal reflection
  ctx.beginPath();
  ctx.arc(
    b.x + b.r * 0.28,
    b.y + b.r * 0.3,
    b.r * 0.28,
    Math.PI * 0.08,
    Math.PI * 0.48,
  );
  ctx.strokeStyle = `hsla(${(b.hue + 120) % 360}, 95%, 76%, 0.65)`;
  ctx.lineWidth = Math.max(1, b.r * 0.055);
  ctx.stroke();

  ctx.restore();
}

export function HeroBubbles() {
  const canvasRef = useRef<HTMLCanvasElement | null>(null);

  useEffect(() => {
    const canvas = canvasRef.current;
    if (!canvas) return;
    const ctx = canvas.getContext("2d");
    if (!ctx) return;

    const prefersReduced = window.matchMedia(
      "(prefers-reduced-motion: reduce)",
    ).matches;

    let width = canvas.clientWidth || 800;
    let height = canvas.clientHeight || 420;
    const dpr = Math.min(window.devicePixelRatio || 1, 2);

    const resize = () => {
      width = canvas.clientWidth || 800;
      height = canvas.clientHeight || 420;
      canvas.width = Math.round(width * dpr);
      canvas.height = Math.round(height * dpr);
      ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
    };
    resize();

    const observer = new ResizeObserver(resize);
    observer.observe(canvas);

    const bubbles: Bubble[] = Array.from({ length: TARGET_COUNT }, () =>
      createBubble(width, height, true),
    );
    const droplets: Droplet[] = [];
    const rings: PopRing[] = [];

    const popBubble = (b: Bubble) => {
      rings.push({
        x: b.x,
        y: b.y,
        r: b.r * 0.9,
        maxR: b.r * 1.45,
        hue: b.hue,
        life: 0,
        maxLife: 24,
      });
      const count = Math.min(14, Math.max(7, Math.round(b.r / 3.5)));
      for (let i = 0; i < count; i++) {
        const theta = (i / count) * Math.PI * 2 + rand(-0.25, 0.25);
        const spd = rand(1.1, 2.8);
        droplets.push({
          x: b.x + Math.cos(theta) * b.r * 0.85,
          y: b.y + Math.sin(theta) * b.r * 0.85,
          vx: Math.cos(theta) * spd,
          vy: Math.sin(theta) * spd,
          r: rand(1.2, 3.2),
          hue: (b.hue + rand(0, 140)) % 360,
          life: 0,
          maxLife: rand(24, 42),
        });
      }
    };

    if (prefersReduced) {
      ctx.clearRect(0, 0, width, height);
      bubbles.forEach((b) => drawBubble(ctx, b, 0));
      return () => observer.disconnect();
    }

    let rafId = 0;
    let lastTime = performance.now();

    const tick = (now: number) => {
      const dt = Math.min((now - lastTime) / 1000, 0.05);
      lastTime = now;

      ctx.clearRect(0, 0, width, height);

      // Update bubbles
      for (let i = bubbles.length - 1; i >= 0; i--) {
        const b = bubbles[i];
        b.age += dt;
        b.alpha = Math.min(1, b.alpha + dt * 1.8);
        b.wobblePhase += b.wobbleSpeed;

        // Gentle organic sway
        b.vx += Math.sin(now * 0.0007 + i * 1.7) * 0.004;
        b.vy += Math.cos(now * 0.0006 + i * 2.1) * 0.004;
        const speed = Math.hypot(b.vx, b.vy);
        if (speed > 0.72) {
          b.vx = (b.vx / speed) * 0.72;
          b.vy = (b.vy / speed) * 0.72;
        }

        b.x += b.vx * 60 * dt;
        b.y += b.vy * 60 * dt;

        // Soft bounce inside the hero box
        if (b.x - b.r < 0) {
          b.x = b.r;
          b.vx = Math.abs(b.vx);
        } else if (b.x + b.r > width) {
          b.x = width - b.r;
          b.vx = -Math.abs(b.vx);
        }
        if (b.y - b.r < 0) {
          b.y = b.r;
          b.vy = Math.abs(b.vy);
        } else if (b.y + b.r > height) {
          b.y = height - b.r;
          b.vy = -Math.abs(b.vy);
        }

        // Natural pop when big or old
        if (b.age >= b.maxAge || b.r >= MAX_MERGED_RADIUS) {
          popBubble(b);
          bubbles.splice(i, 1);
        }
      }

      // Merge colliding bubbles (conserve area + momentum + add jelly wobble)
      for (let i = bubbles.length - 1; i >= 0; i--) {
        for (let j = i - 1; j >= 0; j--) {
          const a = bubbles[i];
          const b = bubbles[j];
          if (!a || !b) continue;
          const dist = Math.hypot(a.x - b.x, a.y - b.y);
          if (dist < (a.r + b.r) * 0.76) {
            const areaA = a.r * a.r;
            const areaB = b.r * b.r;
            const total = areaA + areaB;
            const newR = Math.sqrt(total);

            if (newR >= MAX_MERGED_RADIUS) {
              popBubble(a.r >= b.r ? a : b);
              bubbles.splice(i, 1);
              bubbles.splice(j, 1);
              break;
            }

            b.x = (a.x * areaA + b.x * areaB) / total;
            b.y = (a.y * areaA + b.y * areaB) / total;
            b.vx = (a.vx * areaA + b.vx * areaB) / total;
            b.vy = (a.vy * areaA + b.vy * areaB) / total;
            b.r = newR;
            b.wobbleAmp = Math.min(0.11, b.wobbleAmp + 0.035);
            b.hue = (a.hue + b.hue) / 2;
            bubbles.splice(i, 1);
            break;
          }
        }
      }

      // Gently decay wobble amplitude back to calm
      for (const b of bubbles) {
        if (b.wobbleAmp > 0.055) b.wobbleAmp -= 0.0008;
      }

      // Respawn to keep the cluster alive
      if (bubbles.length < TARGET_COUNT && Math.random() < 0.04) {
        bubbles.push(createBubble(width, height, false));
      }

      // Render bubbles
      for (const b of bubbles) {
        drawBubble(ctx, b, now);
      }

      // Render expanding pop rings
      for (let i = rings.length - 1; i >= 0; i--) {
        const ring = rings[i];
        ring.life += 1;
        const p = ring.life / ring.maxLife;
        ring.r = ring.r + (ring.maxR - ring.r) * 0.16;
        ctx.save();
        ctx.globalAlpha = (1 - p) * 0.65;
        ctx.beginPath();
        ctx.arc(ring.x, ring.y, ring.r, 0, Math.PI * 2);
        ctx.strokeStyle = `hsla(${ring.hue}, 100%, 76%, 1)`;
        ctx.lineWidth = Math.max(0.8, 2.2 * (1 - p));
        ctx.stroke();
        ctx.restore();
        if (ring.life >= ring.maxLife) rings.splice(i, 1);
      }

      // Render shimmering burst droplets
      for (let i = droplets.length - 1; i >= 0; i--) {
        const d = droplets[i];
        d.life += 1;
        d.x += d.vx;
        d.y += d.vy;
        d.vx *= 0.96;
        d.vy *= 0.96;
        const p = d.life / d.maxLife;
        ctx.save();
        ctx.globalAlpha = 1 - p;
        ctx.beginPath();
        ctx.arc(d.x, d.y, d.r * (1 - p * 0.4), 0, Math.PI * 2);
        ctx.fillStyle = `hsla(${d.hue}, 100%, 78%, 1)`;
        ctx.shadowColor = `hsla(${d.hue}, 100%, 72%, 0.9)`;
        ctx.shadowBlur = 8;
        ctx.fill();
        ctx.restore();
        if (d.life >= d.maxLife) droplets.splice(i, 1);
      }

      rafId = window.requestAnimationFrame(tick);
    };

    rafId = window.requestAnimationFrame(tick);

    return () => {
      window.cancelAnimationFrame(rafId);
      observer.disconnect();
    };
  }, []);

  return (
    <canvas
      ref={canvasRef}
      aria-hidden="true"
      className="pointer-events-none absolute inset-0 h-full w-full"
    />
  );
}
