import React, { useEffect, useRef } from 'react'
import { WeatherCondition } from '../types/widget'

interface WeatherSceneLayerProps {
  condition: WeatherCondition
}

interface Drop {
  x: number
  y: number
  speed: number
  length: number
  opacity: number
  layer: number
}

interface Flake {
  x: number
  y: number
  radius: number
  speed: number
  swayAmp: number
  swayFreq: number
  phase: number
  opacity: number
}

interface Star {
  x: number
  y: number
  radius: number
  phase: number
  speed: number
}

interface Cloud {
  x: number
  y: number
  scale: number
  speed: number
  opacity: number
}

interface FogBand {
  x: number
  y: number
  width: number
  height: number
  speed: number
  opacity: number
}

interface LightningBolt {
  points: { x: number; y: number }[]
  branches: { x1: number; y1: number; x2: number; y2: number }[]
  alpha: number
}

export const WeatherSceneLayer: React.FC<WeatherSceneLayerProps> = ({ condition }) => {
  const canvasRef = useRef<HTMLCanvasElement | null>(null)

  useEffect(() => {
    const canvas = canvasRef.current
    if (!canvas) return
    const ctx = canvas.getContext('2d')
    if (!ctx) return

    const prefersReducedMotion =
      typeof window !== 'undefined' &&
      window.matchMedia &&
      window.matchMedia('(prefers-reduced-motion: reduce)').matches

    let width = canvas.parentElement?.clientWidth || 420
    let height = canvas.parentElement?.clientHeight || 240
    let dpr = Math.min(window.devicePixelRatio || 1, 2)

    const resize = () => {
      if (!canvas || !canvas.parentElement) return
      width = Math.max(canvas.parentElement.clientWidth, 160)
      height = Math.max(canvas.parentElement.clientHeight, 120)
      dpr = Math.min(window.devicePixelRatio || 1, 2)
      canvas.width = Math.round(width * dpr)
      canvas.height = Math.round(height * dpr)
      ctx.setTransform(dpr, 0, 0, dpr, 0, 0)
    }

    resize()
    let observer: ResizeObserver | null = null
    if (typeof ResizeObserver !== 'undefined' && canvas.parentElement) {
      observer = new ResizeObserver(resize)
      observer.observe(canvas.parentElement)
    }

    // Seed particles cleanly for each condition
    const drops: Drop[] = Array.from(
      { length: condition === 'thunderstorm' ? 115 : condition === 'rain' ? 80 : 0 },
      () => {
        const layer = Math.random()
        return {
          x: Math.random() * (width + 80) - 40,
          y: Math.random() * height,
          speed: 320 + layer * 360,
          length: 10 + layer * 16,
          opacity: 0.22 + layer * 0.42,
          layer,
        }
      }
    )

    const flakes: Flake[] = Array.from(
      { length: condition === 'snow' ? 68 : 0 },
      () => {
        const depth = Math.random()
        return {
          x: Math.random() * width,
          y: Math.random() * height,
          radius: 1.1 + depth * 2.5,
          speed: 22 + depth * 36,
          swayAmp: 8 + depth * 18,
          swayFreq: 0.8 + Math.random() * 1.4,
          phase: Math.random() * Math.PI * 2,
          opacity: 0.35 + depth * 0.55,
        }
      }
    )

    const stars: Star[] = Array.from(
      { length: condition === 'clear_night' ? 46 : 0 },
      () => ({
        x: Math.random() * width,
        y: Math.random() * (height * 0.72),
        radius: 0.7 + Math.random() * 1.3,
        phase: Math.random() * Math.PI * 2,
        speed: 1.2 + Math.random() * 2.4,
      })
    )

    const clouds: Cloud[] = Array.from(
      {
        length:
          condition === 'cloudy'
            ? 7
            : condition === 'partly_cloudy'
              ? 4
              : condition === 'rain' || condition === 'thunderstorm'
                ? 5
                : 0,
      },
      (_, i) => ({
        x: ((i * 1.3) % 1.4) * width - width * 0.2,
        y: 18 + (i % 3) * (height * 0.14),
        scale: 0.65 + (i % 3) * 0.28,
        speed: (8 + (i % 4) * 5) * (condition === 'thunderstorm' ? 1.8 : 1),
        opacity:
          condition === 'thunderstorm'
            ? 0.26 + (i % 3) * 0.08
            : condition === 'cloudy'
              ? 0.24 + (i % 3) * 0.08
              : 0.2 + (i % 2) * 0.08,
      })
    )

    const fogBands: FogBand[] = Array.from(
      { length: condition === 'fog' ? 6 : 0 },
      (_, i) => ({
        x: (i * 0.25 - 0.2) * width,
        y: height * (0.15 + i * 0.13),
        width: width * (0.85 + (i % 2) * 0.35),
        height: 36 + (i % 3) * 14,
        speed: (i % 2 === 0 ? 1 : -1) * (10 + i * 3),
        opacity: 0.14 + (i % 3) * 0.05,
      })
    )

    let shootingStar: { x: number; y: number; vx: number; vy: number; life: number } | null = null
    let nextShootingStarAt = 3.5

    let activeLightning: LightningBolt | null = null
    let flashIntensity = 0
    let nextLightningAt = 1.6

    const spawnLightning = (): LightningBolt => {
      const startX = width * (0.2 + Math.random() * 0.6)
      const points: { x: number; y: number }[] = [{ x: startX, y: 0 }]
      const branches: { x1: number; y1: number; x2: number; y2: number }[] = []
      let currX = startX
      let currY = 0
      const segments = 7
      for (let i = 0; i < segments; i++) {
        currX += (Math.random() - 0.5) * 34
        currY += height / segments
        points.push({ x: currX, y: currY })
        if (i >= 1 && i <= 4 && Math.random() > 0.35) {
          branches.push({
            x1: currX,
            y1: currY,
            x2: currX + (Math.random() > 0.5 ? 1 : -1) * (18 + Math.random() * 24),
            y2: currY + 20 + Math.random() * 24,
          })
        }
      }
      return { points, branches, alpha: 1 }
    }

    const drawCloud = (cx: number, cy: number, scale: number, fill: string) => {
      ctx.save()
      ctx.translate(cx, cy)
      ctx.scale(scale, scale)
      ctx.fillStyle = fill
      ctx.beginPath()
      ctx.arc(0, 0, 26, 0, Math.PI * 2)
      ctx.arc(24, -8, 30, 0, Math.PI * 2)
      ctx.arc(54, -2, 24, 0, Math.PI * 2)
      ctx.arc(74, 8, 18, 0, Math.PI * 2)
      ctx.arc(-22, 8, 18, 0, Math.PI * 2)
      ctx.fill()
      ctx.restore()
    }

    let animId = 0
    let lastTime = performance.now()
    let elapsed = 0

    const renderFrame = (now: number) => {
      const dt = Math.min((now - lastTime) / 1000, 0.05)
      lastTime = now
      elapsed += dt

      ctx.clearRect(0, 0, width, height)

      // 1. CLEAR DAY: Glowing sun orb, subtle rotating rays, warm floating dust motes
      if (condition === 'clear_day' || condition === 'partly_cloudy') {
        const sunX = width * 0.84
        const sunY = height * 0.22
        const pulse = 1 + Math.sin(elapsed * 1.4) * 0.05

        // Rotating soft rays
        ctx.save()
        ctx.translate(sunX, sunY)
        ctx.rotate(elapsed * 0.08)
        const rayCount = 10
        for (let i = 0; i < rayCount; i++) {
          ctx.rotate((Math.PI * 2) / rayCount)
          const rayGrad = ctx.createLinearGradient(0, 0, width * 0.45, 0)
          rayGrad.addColorStop(0, 'rgba(254, 240, 138, 0.18)')
          rayGrad.addColorStop(1, 'rgba(254, 240, 138, 0)')
          ctx.fillStyle = rayGrad
          ctx.beginPath()
          ctx.moveTo(0, -3)
          ctx.lineTo(width * 0.45, -18)
          ctx.lineTo(width * 0.45, 18)
          ctx.lineTo(0, 3)
          ctx.closePath()
          ctx.fill()
        }
        ctx.restore()

        // Outer solar corona
        const glow = ctx.createRadialGradient(sunX, sunY, 4, sunX, sunY, 95 * pulse)
        glow.addColorStop(0, 'rgba(255, 247, 178, 0.92)')
        glow.addColorStop(0.25, 'rgba(253, 224, 71, 0.45)')
        glow.addColorStop(0.6, 'rgba(251, 146, 60, 0.14)')
        glow.addColorStop(1, 'rgba(251, 146, 60, 0)')
        ctx.fillStyle = glow
        ctx.beginPath()
        ctx.arc(sunX, sunY, 95 * pulse, 0, Math.PI * 2)
        ctx.fill()

        // Crisp sun disc
        ctx.fillStyle = 'rgba(255, 251, 214, 0.95)'
        ctx.beginPath()
        ctx.arc(sunX, sunY, 16, 0, Math.PI * 2)
        ctx.fill()
      }

      // 2. CLEAR NIGHT: Crescent moon, moonlight halo, twinkling stars & shooting star
      if (condition === 'clear_night') {
        const moonX = width * 0.84
        const moonY = height * 0.22

        const moonGlow = ctx.createRadialGradient(moonX, moonY, 6, moonX, moonY, 72)
        moonGlow.addColorStop(0, 'rgba(224, 242, 254, 0.36)')
        moonGlow.addColorStop(0.45, 'rgba(147, 197, 253, 0.12)')
        moonGlow.addColorStop(1, 'rgba(147, 197, 253, 0)')
        ctx.fillStyle = moonGlow
        ctx.beginPath()
        ctx.arc(moonX, moonY, 72, 0, Math.PI * 2)
        ctx.fill()

        // Crescent moon
        ctx.save()
        ctx.beginPath()
        ctx.arc(moonX, moonY, 14, 0, Math.PI * 2)
        ctx.fillStyle = 'rgba(241, 245, 249, 0.92)'
        ctx.fill()
        ctx.globalCompositeOperation = 'destination-out'
        ctx.beginPath()
        ctx.arc(moonX + 6, moonY - 4, 12, 0, Math.PI * 2)
        ctx.fill()
        ctx.restore()

        // Twinkling stars
        for (const star of stars) {
          const alpha = 0.25 + 0.65 * (0.5 + 0.5 * Math.sin(elapsed * star.speed + star.phase))
          ctx.fillStyle = `rgba(226, 232, 240, ${alpha.toFixed(2)})`
          ctx.beginPath()
          ctx.arc(star.x, star.y, star.radius, 0, Math.PI * 2)
          ctx.fill()
        }

        // Occasional shooting star
        if (!prefersReducedMotion) {
          if (!shootingStar && elapsed >= nextShootingStarAt) {
            shootingStar = {
              x: width * (0.2 + Math.random() * 0.4),
              y: height * (0.08 + Math.random() * 0.2),
              vx: 260,
              vy: 95,
              life: 0.65,
            }
            nextShootingStarAt = elapsed + 5 + Math.random() * 6
          }
          if (shootingStar) {
            shootingStar.x += shootingStar.vx * dt
            shootingStar.y += shootingStar.vy * dt
            shootingStar.life -= dt
            const alpha = Math.max(0, shootingStar.life / 0.65)
            const tailGrad = ctx.createLinearGradient(
              shootingStar.x,
              shootingStar.y,
              shootingStar.x - 42,
              shootingStar.y - 15
            )
            tailGrad.addColorStop(0, `rgba(255, 255, 255, ${alpha})`)
            tailGrad.addColorStop(1, 'rgba(255, 255, 255, 0)')
            ctx.strokeStyle = tailGrad
            ctx.lineWidth = 1.6
            ctx.beginPath()
            ctx.moveTo(shootingStar.x, shootingStar.y)
            ctx.lineTo(shootingStar.x - 42, shootingStar.y - 15)
            ctx.stroke()
            if (shootingStar.life <= 0) shootingStar = null
          }
        }
      }

      // 3. CLOUDS (partly_cloudy, cloudy, rain, thunderstorm)
      if (clouds.length > 0) {
        const cloudColorBase =
          condition === 'thunderstorm'
            ? '30, 27, 56'
            : condition === 'rain'
              ? '51, 65, 85'
              : condition === 'cloudy'
                ? '148, 163, 184'
                : '255, 255, 255'

        for (const c of clouds) {
          if (!prefersReducedMotion) {
            c.x += c.speed * dt
            if (c.x - 90 > width) {
              c.x = -140
            }
          }
          drawCloud(c.x, c.y, c.scale, `rgba(${cloudColorBase}, ${c.opacity})`)
        }
      }

      // 4. RAIN & THUNDERSTORM RAIN STREAKS
      if (drops.length > 0) {
        const windX = condition === 'thunderstorm' ? -3.8 : -2.2
        ctx.lineCap = 'round'

        for (const d of drops) {
          if (!prefersReducedMotion) {
            d.y += d.speed * dt
            d.x += windX * (d.speed * dt * 0.08)
            if (d.y > height + 10) {
              d.y = -d.length - Math.random() * 20
              d.x = Math.random() * (width + 80) - 20
            }
          }
          ctx.strokeStyle = `rgba(186, 230, 253, ${d.opacity})`
          ctx.lineWidth = 0.8 + d.layer * 0.8
          ctx.beginPath()
          ctx.moveTo(d.x, d.y)
          ctx.lineTo(d.x + windX * 1.4, d.y + d.length)
          ctx.stroke()
        }
      }

      // 5. THUNDERSTORM LIGHTNING FLASHES & BOLTS
      if (condition === 'thunderstorm' && !prefersReducedMotion) {
        if (elapsed >= nextLightningAt) {
          activeLightning = spawnLightning()
          flashIntensity = 0.55
          nextLightningAt = elapsed + 2.5 + Math.random() * 4.5
        }

        if (flashIntensity > 0.01) {
          ctx.fillStyle = `rgba(224, 231, 255, ${flashIntensity * 0.45})`
          ctx.fillRect(0, 0, width, height)
          flashIntensity *= Math.pow(0.08, dt)
        }

        if (activeLightning && activeLightning.alpha > 0.02) {
          ctx.save()
          ctx.strokeStyle = `rgba(224, 242, 254, ${activeLightning.alpha})`
          ctx.shadowColor = 'rgba(167, 139, 250, 0.95)'
          ctx.shadowBlur = 14
          ctx.lineWidth = 2.2
          ctx.beginPath()
          activeLightning.points.forEach((pt, idx) => {
            if (idx === 0) ctx.moveTo(pt.x, pt.y)
            else ctx.lineTo(pt.x, pt.y)
          })
          ctx.stroke()

          ctx.lineWidth = 1.1
          for (const br of activeLightning.branches) {
            ctx.beginPath()
            ctx.moveTo(br.x1, br.y1)
            ctx.lineTo(br.x2, br.y2)
            ctx.stroke()
          }
          ctx.restore()
          activeLightning.alpha *= Math.pow(0.03, dt)
        }
      }

      // 6. SNOWFALL
      if (flakes.length > 0) {
        for (const f of flakes) {
          if (!prefersReducedMotion) {
            f.y += f.speed * dt
            if (f.y > height + 8) {
              f.y = -8
              f.x = Math.random() * width
            }
          }
          const swayX = prefersReducedMotion
            ? 0
            : Math.sin(elapsed * f.swayFreq + f.phase) * f.swayAmp
          ctx.fillStyle = `rgba(248, 250, 252, ${f.opacity})`
          ctx.beginPath()
          ctx.arc(f.x + swayX, f.y, f.radius, 0, Math.PI * 2)
          ctx.fill()
        }
      }

      // 7. MISTY FOG LAYERS
      if (fogBands.length > 0) {
        for (const band of fogBands) {
          if (!prefersReducedMotion) {
            band.x += band.speed * dt
            if (band.speed > 0 && band.x > width + 40) band.x = -band.width
            if (band.speed < 0 && band.x + band.width < -40) band.x = width + 20
          }
          const grad = ctx.createLinearGradient(band.x, band.y, band.x + band.width, band.y)
          grad.addColorStop(0, 'rgba(226, 232, 240, 0)')
          grad.addColorStop(0.5, `rgba(226, 232, 240, ${band.opacity})`)
          grad.addColorStop(1, 'rgba(226, 232, 240, 0)')
          ctx.fillStyle = grad
          ctx.beginPath()
          ctx.roundRect(band.x, band.y, band.width, band.height, band.height / 2)
          ctx.fill()
        }
      }

      if (!prefersReducedMotion) {
        animId = requestAnimationFrame(renderFrame)
      }
    }

    animId = requestAnimationFrame(renderFrame)

    return () => {
      cancelAnimationFrame(animId)
      if (observer) observer.disconnect()
    }
  }, [condition])

  return (
    <>
      <canvas
        ref={canvasRef}
        aria-hidden="true"
        className="absolute inset-0 w-full h-full pointer-events-none z-0"
      />
      {/* Contrast scrim ensuring clock digits & secondary city labels remain WCAG legible across bright & dark skies */}
      <div
        aria-hidden="true"
        className="absolute inset-0 bg-gradient-to-b from-black/15 via-black/25 to-black/55 pointer-events-none z-0"
      />
    </>
  )
}
