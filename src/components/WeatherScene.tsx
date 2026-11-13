import React from 'react'
import { WeatherCondition } from '../types/widget'

interface WeatherSceneProps {
  condition: WeatherCondition
}

// Deterministic particle arrays so second-by-second clock ticks never reset animations
const RAIN_DROPS = Array.from({ length: 28 }, (_, i) => ({
  id: i,
  left: `${(i * 3.7 + (i % 3) * 1.4) % 102}%`,
  height: `${14 + (i % 4) * 7}px`,
  duration: `${0.52 + (i % 5) * 0.11}s`,
  delay: `${-((i * 0.23) % 1.4)}s`,
  opacity: 0.35 + (i % 4) * 0.15,
}))

const STORM_DROPS = Array.from({ length: 36 }, (_, i) => ({
  id: i,
  left: `${(i * 2.9 + (i % 3) * 1.2) % 104}%`,
  height: `${18 + (i % 4) * 8}px`,
  duration: `${0.38 + (i % 5) * 0.08}s`,
  delay: `${-((i * 0.19) % 1.2)}s`,
  opacity: 0.45 + (i % 4) * 0.14,
}))

const SNOW_FLAKES = Array.from({ length: 28 }, (_, i) => ({
  id: i,
  left: `${(i * 3.6 + (i % 4) * 1.5) % 98}%`,
  size: `${3 + (i % 4) * 1.8}px`,
  duration: `${2.8 + (i % 6) * 0.7}s`,
  delay: `${-((i * 0.65) % 4.2)}s`,
  opacity: 0.45 + (i % 4) * 0.14,
  blur: i % 3 === 0 ? '1px' : '0px',
}))

const NIGHT_STARS = Array.from({ length: 24 }, (_, i) => ({
  id: i,
  left: `${(i * 4.3 + (i % 5) * 3.1) % 96 + 2}%`,
  top: `${(i * 7.1 + (i % 3) * 5.2) % 68 + 4}%`,
  size: `${1.5 + (i % 3) * 0.9}px`,
  duration: `${2.2 + (i % 5) * 0.7}s`,
  delay: `${(i * 0.37) % 2.8}s`,
}))

const CloudShape: React.FC<{ className?: string; opacity?: number }> = ({
  className = '',
  opacity = 0.28,
}) => (
  <svg
    viewBox="0 0 220 90"
    fill="currentColor"
    className={className}
    style={{ opacity }}
    aria-hidden="true"
  >
    <path d="M46 76h126c17.7 0 32-13.4 32-30 0-15.4-12.3-28.1-28-29.8C171.2 6.8 158.6 0 144 0c-16.8 0-31.3 9.7-37.9 23.8C101.4 20.8 95.8 19 89.8 19c-14.2 0-26 10.3-28.4 23.8C44.4 44.3 31 57.5 31 73.5c0 .9 0 1.7.1 2.5H46z" />
  </svg>
)

export const WeatherScene: React.FC<WeatherSceneProps> = ({ condition }) => {
  return (
    <div className="absolute inset-0 pointer-events-none overflow-hidden z-0 select-none">
      {/* 1. CLEAR DAY (Sunny sky, sun orb, rotating sun rays, warm atmospheric bloom) */}
      {condition === 'clear_day' && (
        <>
          {/* Warm atmospheric horizon glow */}
          <div
            className="absolute -top-12 -right-12 w-56 h-56 rounded-full blur-2xl"
            style={{
              background:
                'radial-gradient(circle, rgba(255,223,128,0.65) 0%, rgba(253,186,116,0.28) 45%, transparent 72%)',
            }}
          />
          {/* Rotating sunbeam rays */}
          <div className="absolute -top-16 -right-16 w-64 h-64 animate-weather-sun-spin opacity-35">
            <svg viewBox="0 0 200 200" className="w-full h-full text-amber-200" aria-hidden="true">
              {Array.from({ length: 12 }, (_, idx) => (
                <rect
                  key={idx}
                  x="97"
                  y="6"
                  width="6"
                  height="38"
                  rx="3"
                  fill="currentColor"
                  transform={`rotate(${idx * 30} 100 100)`}
                />
              ))}
            </svg>
          </div>
          {/* Bright sun core */}
          <div
            className="absolute top-3 right-5 w-14 h-14 rounded-full animate-pulse"
            style={{
              background:
                'radial-gradient(circle, rgba(255,250,220,0.95) 0%, rgba(253,224,71,0.75) 55%, rgba(251,191,36,0) 100%)',
              boxShadow: '0 0 36px rgba(253,224,71,0.75)',
            }}
          />
          {/* Subtle lens flare */}
          <div className="absolute top-16 right-24 w-6 h-6 rounded-full bg-amber-100/20 blur-[2px]" />
          <div className="absolute top-24 right-36 w-3.5 h-3.5 rounded-full bg-white/15 blur-[1px]" />
        </>
      )}

      {/* 2. CLEAR NIGHT (Twinkling starfield, crescent moon, subtle nebula) */}
      {condition === 'clear_night' && (
        <>
          <div
            className="absolute -top-10 -left-10 w-64 h-44 rounded-full blur-3xl opacity-35"
            style={{
              background: 'radial-gradient(circle, rgba(99,102,241,0.45) 0%, transparent 70%)',
            }}
          />
          {NIGHT_STARS.map((star) => (
            <span
              key={star.id}
              className="absolute rounded-full bg-white animate-weather-twinkle"
              style={{
                left: star.left,
                top: star.top,
                width: star.size,
                height: star.size,
                boxShadow: '0 0 6px rgba(255,255,255,0.85)',
                animationDuration: star.duration,
                animationDelay: star.delay,
              }}
            />
          ))}
          {/* Crescent moon */}
          <div className="absolute top-3 right-5 w-12 h-12 flex items-center justify-center">
            <div className="absolute inset-0 rounded-full bg-sky-200/20 blur-xl" />
            <svg viewBox="0 0 64 64" className="w-10 h-10 text-amber-100/90 drop-shadow-[0_0_10px_rgba(254,243,199,0.55)]" aria-hidden="true">
              <path
                fill="currentColor"
                d="M42.6 43.4c-9.9 0-18-8-18-18 0-5.4 2.4-10.3 6.2-13.6C21.5 13 14.3 20.9 14.3 30.5c0 10.5 8.5 19 19 19 7.8 0 14.5-4.7 17.4-11.4-2.4 3.2-5.1 5.3-8.1 5.3z"
              />
            </svg>
          </div>
        </>
      )}

      {/* 3. PARTLY CLOUDY (Warm sun peeking + drifting soft clouds) */}
      {condition === 'partly_cloudy' && (
        <>
          <div
            className="absolute -top-8 right-6 w-28 h-28 rounded-full blur-xl"
            style={{
              background:
                'radial-gradient(circle, rgba(253,224,71,0.75) 0%, rgba(251,191,36,0.28) 52%, transparent 72%)',
            }}
          />
          <div
            className="absolute top-3 right-12 w-12 h-12 rounded-full"
            style={{
              background:
                'radial-gradient(circle, rgba(255,248,200,0.92) 0%, rgba(253,224,71,0.65) 65%, transparent 100%)',
            }}
          />
          <div
            className="absolute top-2 -left-6 w-56 text-white animate-weather-cloud"
            style={{ animationDuration: '18s' }}
          >
            <CloudShape opacity={0.34} />
          </div>
          <div
            className="absolute top-8 right-0 w-48 text-slate-100 animate-weather-cloud"
            style={{ animationDuration: '24s', animationDelay: '-6s' }}
          >
            <CloudShape opacity={0.42} />
          </div>
          <div
            className="absolute bottom-10 left-1/3 w-44 text-sky-100 animate-weather-cloud"
            style={{ animationDuration: '28s', animationDelay: '-12s' }}
          >
            <CloudShape opacity={0.2} />
          </div>
        </>
      )}

      {/* 4. CLOUDY / OVERCAST (Multi-layered slow drifting clouds) */}
      {condition === 'cloudy' && (
        <>
          <div
            className="absolute -top-4 -left-8 w-64 text-slate-200 animate-weather-cloud"
            style={{ animationDuration: '22s' }}
          >
            <CloudShape opacity={0.32} />
          </div>
          <div
            className="absolute top-4 right-0 w-60 text-slate-300 animate-weather-cloud"
            style={{ animationDuration: '26s', animationDelay: '-9s' }}
          >
            <CloudShape opacity={0.28} />
          </div>
          <div
            className="absolute top-14 left-1/4 w-56 text-slate-100 animate-weather-cloud"
            style={{ animationDuration: '30s', animationDelay: '-15s' }}
          >
            <CloudShape opacity={0.22} />
          </div>
        </>
      )}

      {/* 5. RAIN (Dark rain clouds + diagonal falling rain streaks + mist) */}
      {condition === 'rain' && (
        <>
          <div
            className="absolute -top-6 -left-6 w-64 text-slate-400 animate-weather-cloud"
            style={{ animationDuration: '20s' }}
          >
            <CloudShape opacity={0.3} />
          </div>
          <div
            className="absolute -top-4 right-0 w-60 text-slate-300 animate-weather-cloud"
            style={{ animationDuration: '25s', animationDelay: '-8s' }}
          >
            <CloudShape opacity={0.24} />
          </div>
          {RAIN_DROPS.map((drop) => (
            <span
              key={drop.id}
              className="absolute top-0 w-[1.5px] rounded-full animate-weather-rain"
              style={{
                left: drop.left,
                height: drop.height,
                opacity: drop.opacity,
                background: 'linear-gradient(to bottom, transparent, rgba(147,197,253,0.95))',
                animationDuration: drop.duration,
                animationDelay: drop.delay,
              }}
            />
          ))}
          <div className="absolute inset-x-0 bottom-0 h-10 bg-gradient-to-t from-sky-300/10 to-transparent" />
        </>
      )}

      {/* 6. THUNDERSTORM (Storm clouds + heavy diagonal rain + lightning flashes & bolt) */}
      {condition === 'thunderstorm' && (
        <>
          {/* Lightning sky flash */}
          <div className="absolute inset-0 bg-indigo-200/30 animate-weather-lightning mix-blend-screen" />

          {/* Storm cloud deck */}
          <div
            className="absolute -top-6 -left-8 w-72 text-slate-500 animate-weather-cloud"
            style={{ animationDuration: '16s' }}
          >
            <CloudShape opacity={0.42} />
          </div>
          <div
            className="absolute -top-4 right-0 w-64 text-indigo-300 animate-weather-cloud"
            style={{ animationDuration: '21s', animationDelay: '-5s' }}
          >
            <CloudShape opacity={0.3} />
          </div>

          {/* Branching lightning bolt */}
          <svg
            viewBox="0 0 80 120"
            className="absolute top-2 right-10 w-16 h-24 text-amber-100 animate-weather-bolt drop-shadow-[0_0_14px_rgba(199,210,254,0.95)]"
            fill="currentColor"
            aria-hidden="true"
          >
            <polygon points="42,0 18,54 36,54 24,116 62,48 42,48" />
          </svg>

          {/* Heavy rain streaks */}
          {STORM_DROPS.map((drop) => (
            <span
              key={drop.id}
              className="absolute top-0 w-[1.5px] rounded-full animate-weather-rain"
              style={{
                left: drop.left,
                height: drop.height,
                opacity: drop.opacity,
                background: 'linear-gradient(to bottom, transparent, rgba(186,230,253,0.95))',
                animationDuration: drop.duration,
                animationDelay: drop.delay,
              }}
            />
          ))}
        </>
      )}

      {/* 7. SNOW (Soft winter clouds + swaying snowflakes + frosted bottom rim) */}
      {condition === 'snow' && (
        <>
          <div
            className="absolute -top-6 left-0 w-64 text-slate-200 animate-weather-cloud"
            style={{ animationDuration: '28s' }}
          >
            <CloudShape opacity={0.22} />
          </div>
          {SNOW_FLAKES.map((flake) => (
            <span
              key={flake.id}
              className="absolute top-0 rounded-full bg-white animate-weather-snow"
              style={{
                left: flake.left,
                width: flake.size,
                height: flake.size,
                opacity: flake.opacity,
                filter: flake.blur !== '0px' ? `blur(${flake.blur})` : undefined,
                boxShadow: '0 0 6px rgba(255,255,255,0.75)',
                animationDuration: flake.duration,
                animationDelay: flake.delay,
              }}
            />
          ))}
          <div className="absolute inset-x-0 bottom-0 h-8 bg-gradient-to-t from-white/15 to-transparent" />
        </>
      )}

      {/* 8. FOG (Layered drifting atmospheric mist bands) */}
      {condition === 'fog' && (
        <>
          <div
            className="absolute top-4 -left-16 right-[-4rem] h-16 rounded-full blur-xl animate-weather-fog"
            style={{
              background:
                'linear-gradient(90deg, transparent, rgba(226,232,240,0.42), rgba(203,213,225,0.28), transparent)',
              animationDuration: '12s',
            }}
          />
          <div
            className="absolute top-20 -left-16 right-[-4rem] h-20 rounded-full blur-2xl animate-weather-fog"
            style={{
              background:
                'linear-gradient(90deg, transparent, rgba(203,213,225,0.48), rgba(226,232,240,0.34), transparent)',
              animationDuration: '16s',
              animationDelay: '-5s',
            }}
          />
          <div
            className="absolute bottom-2 -left-16 right-[-4rem] h-16 rounded-full blur-xl animate-weather-fog"
            style={{
              background:
                'linear-gradient(90deg, transparent, rgba(241,245,249,0.38), rgba(203,213,225,0.25), transparent)',
              animationDuration: '19s',
              animationDelay: '-9s',
            }}
          />
        </>
      )}

      {/* Subtle contrast scrim for crisp clock legibility over bright skies & snow/rain */}
      <div className="absolute inset-0 bg-gradient-to-b from-black/15 via-black/20 to-black/45" />
    </div>
  )
}
