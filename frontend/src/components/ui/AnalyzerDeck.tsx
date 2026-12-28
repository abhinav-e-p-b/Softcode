/*
 * Original SoftCode "Static Analyzer Deck" animation.
 * Retro hardware concept inspired by Uiverse.io by Praashoo7:
 * https://uiverse.io/Praashoo7/jolly-bulldog-31 (MIT License, Copyright (c) Praashoo7)
 */

import "./AnalyzerDeck.css";

const STARS = [
  { top: "10%", left: "6%", size: "md", color: "white", delay: "0.2s", dur: "3.1s" },
  { top: "18%", left: "16%", size: "sm", color: "blue", delay: "1.1s", dur: "2.8s" },
  { top: "28%", left: "9%", size: "lg", color: "yellow", delay: "0.7s", dur: "3.6s" },
  { top: "48%", left: "5%", size: "sm", color: "white", delay: "1.8s", dur: "2.9s" },
  { top: "68%", left: "12%", size: "md", color: "blue", delay: "0.4s", dur: "3.4s" },
  { top: "82%", left: "8%", size: "sm", color: "white", delay: "2.1s", dur: "3.0s" },
  { top: "14%", left: "28%", size: "sm", color: "yellow", delay: "1.5s", dur: "3.5s" },
  { top: "74%", left: "26%", size: "sm", color: "white", delay: "0.9s", dur: "2.7s" },
  { top: "12%", left: "72%", size: "sm", color: "white", delay: "0.5s", dur: "3.3s" },
  { top: "24%", left: "84%", size: "lg", color: "blue", delay: "1.4s", dur: "3.7s" },
  { top: "16%", left: "92%", size: "sm", color: "yellow", delay: "0.1s", dur: "2.9s" },
  { top: "42%", left: "94%", size: "md", color: "white", delay: "1.9s", dur: "3.2s" },
  { top: "58%", left: "87%", size: "sm", color: "yellow", delay: "0.6s", dur: "2.8s" },
  { top: "72%", left: "76%", size: "md", color: "white", delay: "1.2s", dur: "3.6s" },
  { top: "84%", left: "90%", size: "md", color: "blue", delay: "2.3s", dur: "3.1s" },
  { top: "64%", left: "21%", size: "sm", color: "yellow", delay: "1.7s", dur: "3.4s" },
  { top: "34%", left: "79%", size: "sm", color: "white", delay: "0.3s", dur: "2.6s" },
  { top: "88%", left: "44%", size: "sm", color: "white", delay: "1.3s", dur: "3.5s" },
] as const;

export function StarfieldBackdrop() {
  return (
    <>
      <div className="sc-star-grid" aria-hidden="true" />
      <div className="sc-stars-layer" aria-hidden="true">
        {STARS.map((star, index) => (
          <span
            key={index}
            className={`sc-star sc-star-${star.size} sc-star-${star.color}`}
            style={{
              top: star.top,
              left: star.left,
              animationDelay: star.delay,
              animationDuration: star.dur,
            }}
          />
        ))}
      </div>
    </>
  );
}

export function AnalyzerDeck() {
  return (
    <div className="sc-deck-wrap" aria-hidden="true">
      <div className="sc-deck-chassis">
        <div className="sc-deck-screw-row">
          <span className="sc-deck-screw">+</span>
          <span className="sc-deck-screw">+</span>
        </div>

        <div className="sc-deck-label">
          <div className="sc-deck-label-top">
            <span>TASKFLOW.ZIP</span>
            <span className="sc-deck-label-tag">STATIC SCAN</span>
          </div>
          <div className="sc-deck-rule-line" />
          <div className="sc-deck-rule-line" />

          <div className="sc-deck-band">
            <div className="sc-deck-window">
              <div className="sc-deck-reel-group">
                <div className="sc-deck-reel" />
                <span className="sc-deck-reel-name">AST</span>
              </div>

              <div className="sc-deck-ribbon">
                <div className="sc-deck-pulse" />
              </div>

              <div className="sc-deck-reel-group">
                <div className="sc-deck-reel sc-deck-reel-rule" />
                <span className="sc-deck-reel-name">RULE</span>
              </div>
            </div>
          </div>

          <div className="sc-deck-strip">ARCH-01 · ARCH-02</div>
        </div>

        <div className="sc-deck-slot-wrap">
          <div className="sc-deck-slot">
            <div className="sc-deck-leds">
              <span className="sc-deck-led sc-deck-led-green" />
              <span className="sc-deck-led sc-deck-led-yellow" />
              <span className="sc-deck-led sc-deck-led-blue" />
            </div>
            <span className="sc-deck-screw">+</span>
            <div className="sc-deck-vents">
              <span className="sc-deck-vent" />
              <span className="sc-deck-vent" />
            </div>
          </div>
        </div>

        <div className="sc-deck-screw-row">
          <span className="sc-deck-screw">+</span>
          <span className="sc-deck-screw">+</span>
        </div>
      </div>
    </div>
  );
}

/**
 * Original SoftCode side-scrolling pixel builder sprite (retro runner style,
 * zero copyrighted characters/art per DESIGN.md).
 */
export function PixelRunnerTrack() {
  return (
    <div className="sc-runner-track" aria-hidden="true">
      {/* Small pixel block the runner hops over */}
      <div className="sc-runner-block">?</div>

      <div className="sc-runner-mover">
        <div className="sc-runner-hop">
          <svg
            viewBox="0 0 14 14"
            shapeRendering="crispEdges"
            className="sc-runner-sprite"
          >
            {/* Yellow builder cap */}
            <rect x="4" y="1" width="6" height="2" fill="#FACC15" />
            <rect x="4" y="2" width="8" height="1" fill="#FACC15" />
            {/* Head + blue visor */}
            <rect x="4" y="3" width="6" height="4" fill="#F5F7FA" />
            <rect x="7" y="4" width="3" height="2" fill="#16AAFF" />
            {/* Green backpack */}
            <rect x="2" y="7" width="2" height="4" fill="#84CC16" />
            {/* Blue jacket torso + arm */}
            <rect x="4" y="7" width="5" height="4" fill="#16AAFF" />
            <rect x="9" y="8" width="2" height="2" fill="#FACC15" />
            {/* Running legs (frame A) */}
            <g className="sc-runner-leg-a">
              <rect x="4" y="11" width="2" height="3" fill="#9AA6BF" />
              <rect x="8" y="11" width="2" height="2" fill="#9AA6BF" />
              <rect x="9" y="12" width="2" height="1" fill="#FACC15" />
            </g>
            {/* Running legs (frame B) */}
            <g className="sc-runner-leg-b">
              <rect x="5" y="11" width="2" height="2" fill="#9AA6BF" />
              <rect x="3" y="12" width="2" height="1" fill="#FACC15" />
              <rect x="7" y="11" width="2" height="3" fill="#9AA6BF" />
            </g>
          </svg>
        </div>
      </div>

      <div className="sc-runner-ground" />
    </div>
  );
}
