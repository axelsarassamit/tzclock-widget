"""Native continuous weather and solar-sky scenes using pure Android VectorDrawables
and AnimatedVectorDrawables.

Animators run directly in the launcher via animated-selector (window focus) without
repeated widget updates or bitmap frame loops. Covers all 4 solar sky phases
(Dawn, Daylight, Dusk, Night) across Clear, Partly Cloudy, Cloudy, Fog, Rain,
Snow, and Thunderstorm.
"""
from pathlib import Path
import xml.etree.ElementTree as E

A = 'http://schemas.android.com/apk/res/android'
P = 'http://schemas.android.com/aapt'
E.register_namespace('android', A)
E.register_namespace('aapt', P)

RES = Path(__file__).resolve().parents[1] / 'app/src/main/res'

CLOUD = (
    'M46 76h126c17.7 0 32-13.4 32-30 0-15.4-12.3-28.1-28-29.8'
    'C171.2 6.8 158.6 0 144 0c-16.8 0-31.3 9.7-37.9 23.8'
    'C101.4 20.8 95.8 19 89.8 19c-14.2 0-26 10.3-28.4 23.8'
    'C44.4 44.3 31 57.5 31 73.5c0 .9 0 1.7.1 2.5H46z'
)
MOON = (
    'M42.6 43.4c-9.9 0-18-8-18-18 0-5.4 2.4-10.3 6.2-13.6'
    'C21.5 13 14.3 20.9 14.3 30.5c0 10.5 8.5 19 19 19'
    ' 7.8 0 14.5-4.7 17.4-11.4-2.4 3.2-5.1 5.3-8.1 5.3z'
)

# Each scene specifies:
#   sky: list of (offset, hex_color) gradient stops from zenith to horizon
#   kind: clear | partly_cloudy | cloudy | rain | thunderstorm | snow | fog
#   phase: dawn | day | dusk | night
#   bright: whether extra legibility scrim should be applied
SCENES = {
    # --- Clear sky (4 solar phases) ---
    'clear_dawn': dict(
        sky=[(0, '#182449'), (0.42, '#5C446E'), (0.76, '#D97B6C'), (1, '#F6BE8F')],
        kind='clear', phase='dawn', bright=True,
    ),
    'clear_day': dict(
        sky=[(0, '#0D4782'), (0.52, '#1B6EC2'), (1, '#48A3E8')],
        kind='clear', phase='day', bright=True,
    ),
    'clear_dusk': dict(
        sky=[(0, '#121336'), (0.38, '#53255E'), (0.74, '#C44556'), (1, '#F2954E')],
        kind='clear', phase='dusk', bright=True,
    ),
    'clear_night': dict(
        sky=[(0, '#040712'), (0.52, '#0A1128'), (1, '#172347')],
        kind='clear', phase='night', bright=False,
    ),

    # --- Partly cloudy (4 solar phases) ---
    'partly_cloudy_dawn': dict(
        sky=[(0, '#1D294D'), (0.46, '#624A72'), (0.8, '#D28174'), (1, '#EEBA96')],
        kind='partly_cloudy', phase='dawn', bright=True,
    ),
    'partly_cloudy': dict(
        sky=[(0, '#1B3B61'), (0.52, '#315982'), (1, '#567B9C')],
        kind='partly_cloudy', phase='day', bright=True,
    ),
    'partly_cloudy_dusk': dict(
        sky=[(0, '#18183B'), (0.44, '#542D5C'), (0.78, '#B8515D'), (1, '#E68E57')],
        kind='partly_cloudy', phase='dusk', bright=True,
    ),
    'partly_cloudy_night': dict(
        sky=[(0, '#050A18'), (0.52, '#0E1A36'), (1, '#1C2E52')],
        kind='partly_cloudy', phase='night', bright=False,
    ),

    # --- Cloudy / overcast (day, twilight, night) ---
    'cloudy': dict(
        sky=[(0, '#212C3B'), (0.52, '#344154'), (1, '#465468')],
        kind='cloudy', phase='day', bright=False,
    ),
    'cloudy_twilight': dict(
        sky=[(0, '#1B1F36'), (0.52, '#413552'), (1, '#795264')],
        kind='cloudy', phase='dusk', bright=False,
    ),
    'cloudy_night': dict(
        sky=[(0, '#070C18'), (0.52, '#121C30'), (1, '#1E2C45')],
        kind='cloudy', phase='night', bright=False,
    ),

    # --- Fog / mist / haze (day, twilight, night) ---
    'fog': dict(
        sky=[(0, '#1A2431'), (0.52, '#2F3D4D'), (1, '#475769')],
        kind='fog', phase='day', bright=False,
    ),
    'fog_twilight': dict(
        sky=[(0, '#222236'), (0.52, '#4F4258'), (1, '#85656E')],
        kind='fog', phase='dusk', bright=False,
    ),
    'fog_night': dict(
        sky=[(0, '#090E1A'), (0.52, '#152033'), (1, '#24344D')],
        kind='fog', phase='night', bright=False,
    ),

    # --- Rain / drizzle / showers (day, twilight, night) ---
    'rain': dict(
        sky=[(0, '#0C1524'), (0.52, '#17273E'), (1, '#243852')],
        kind='rain', phase='day', bright=False,
    ),
    'rain_twilight': dict(
        sky=[(0, '#131426'), (0.52, '#2B2442'), (1, '#4E3958')],
        kind='rain', phase='dusk', bright=False,
    ),
    'rain_night': dict(
        sky=[(0, '#050914'), (0.52, '#0D1629'), (1, '#17253D')],
        kind='rain', phase='night', bright=False,
    ),

    # --- Snow (day, night) ---
    'snow': dict(
        sky=[(0, '#192638'), (0.52, '#2D425C'), (1, '#4B6584')],
        kind='snow', phase='day', bright=False,
    ),
    'snow_night': dict(
        sky=[(0, '#081020'), (0.52, '#13213B'), (1, '#213557')],
        kind='snow', phase='night', bright=False,
    ),

    # --- Thunderstorm (day, night/classic) ---
    'thunderstorm_day': dict(
        sky=[(0, '#131A2B'), (0.52, '#232C44'), (1, '#343F5C')],
        kind='thunderstorm', phase='day', bright=False,
    ),
    'thunderstorm': dict(
        sky=[(0, '#070514'), (0.52, '#140F2B'), (1, '#211842')],
        kind='thunderstorm', phase='night', bright=False,
    ),
}


def node(parent, tag, **values):
    return E.SubElement(parent, tag, {f'{{{A}}}{k}': str(v) for k, v in values.items()})


def circle(x, y, r):
    return f'M{x - r},{y} a{r},{r} 0 1,0 {r * 2},0 a{r},{r} 0 1,0 {-r * 2},0'


def path(parent, data, **values):
    return node(parent, 'path', pathData=data, **values)


def gradient(target_path, colors, radial=None, vertical=False):
    attr = E.SubElement(target_path, f'{{{P}}}attr', {'name': 'android:fillColor'})
    if radial:
        g = node(attr, 'gradient', type='radial', centerX=radial[0], centerY=radial[1], gradientRadius=radial[2])
    else:
        g = node(
            attr, 'gradient', type='linear',
            startX=0 if vertical else 189,
            startY=0 if vertical else -88,
            endX=0 if vertical else 411,
            endY=300 if vertical else 388,
        )
    for offset, color in colors:
        node(g, 'item', offset=offset, color=color)


def group(parent, name, **v):
    return node(parent, 'group', name=name, **v)


for scene_name, cfg in SCENES.items():
    kind = cfg['kind']
    phase = cfg['phase']
    is_twilight = phase in ('dawn', 'dusk')
    is_night = phase == 'night'

    vector = E.Element(
        'vector',
        {f'{{{A}}}{k}': v for k, v in dict(
            width='600dp', height='300dp', viewportWidth='600', viewportHeight='300'
        ).items()},
    )
    targets = {}

    def anim(name, prop, start, end, duration, reverse=False, delay=0, keys=None, ease=False):
        targets.setdefault(name, []).append(
            dict(prop=prop, start=start, end=end, duration=duration, reverse=reverse, delay=delay, keys=keys, ease=ease)
        )

    sky = path(vector, 'M0,0 H600 V300 H0 Z')
    gradient(sky, cfg['sky'], vertical=is_twilight)

    def glow(name, x, y, r, colors):
        p = path(vector, circle(x, y, r), name=name)
        gradient(p, colors, (x, y, r))
        return p

    def cloud(i, x, y, width, color, alpha, duration, reverse=False):
        start = x + width * (0.1 if reverse else -0.12)
        end = x + width * (-0.12 if reverse else 0.1)
        g = group(vector, f'cloud{i}', translateX=start, translateY=y, scaleX=width / 220, scaleY=width / 220)
        path(g, CLOUD, fillColor=color, fillAlpha=alpha)
        anim(f'cloud{i}', 'translateX', start, end, duration // 2, True, ease=True)

    def add_stars(count, max_y_frac=0.68, base_alpha=0.25, peak_alpha=1.0):
        for i in range(count):
            x = ((i * 4.3 + (i % 5) * 3.1) % 96 + 2) * 6
            y = ((i * 7.1 + (i % 3) * 5.2) % (max_y_frac * 100) + 4) * 3
            g = group(vector, f'star{i}', translateX=x, translateY=y, scaleX=0.85, scaleY=0.85)
            path(g, circle(0, 0, (1.5 + i % 3 * 0.9) / 2), name=f'starDot{i}', fillColor='#FFFFFF', fillAlpha=base_alpha)
            duration = int((2.2 + i % 5 * 0.7) * 500)
            delay = int((i * 0.37 % 2.8) * 1000)
            anim(f'starDot{i}', 'fillAlpha', base_alpha, peak_alpha, duration, True, delay, ease=True)
            for prop in ['scaleX', 'scaleY']:
                anim(f'star{i}', prop, 0.85, 1.2, duration, True, delay, ease=True)

    def add_moon(x=540, y=16, halo_alpha='#44BAE6FD'):
        glow('moonGlow', x + 20, y + 20, 44, [(0, halo_alpha), (1, '#00BAE6FD')])
        moon = group(vector, 'moon', translateX=x, translateY=y, scaleX=0.625, scaleY=0.625)
        path(moon, MOON, fillColor='#E6FEF3C7')

    def add_sun(x, y, bloom_r, core_r, bloom_colors, core_colors, rays_alpha=0.3, ray_color='#FDE68A'):
        glow('sunBloom', x, y, bloom_r, bloom_colors)
        glow('sunCore', x, y, core_r, core_colors)
        anim('sunCore', 'fillAlpha', 0.65, 1.0, 1400, True, ease=True)
        rays = group(vector, 'sunRays', pivotX=x, pivotY=y)
        for i in range(12):
            g = group(rays, f'ray{i}', pivotX=x, pivotY=y, rotation=i * 30)
            path(g, f'M{x - 4},{y - 120} H{x + 4} V{y - 44} H{x - 4} Z', fillColor=ray_color, fillAlpha=rays_alpha)
        anim('sunRays', 'rotation', 0, 360, 40000)

    # --- Celestial bodies & atmospheric glows ---
    if kind in ('clear', 'partly_cloudy'):
        if phase == 'day':
            add_sun(
                552, 40, 155, 28,
                [(0, '#70FFDF80'), (0.45, '#35FDBA74'), (1, '#00FDBA74')],
                [(0, '#F2FFFADE'), (0.55, '#BFFDE047'), (1, '#00FBBF24')],
                rays_alpha=0.3, ray_color='#FDE68A',
            )
        elif phase == 'dawn':
            # Subtle fading morning stars near upper zenith
            add_stars(10 if kind == 'clear' else 6, max_y_frac=0.34, base_alpha=0.12, peak_alpha=0.55)
            # Warm horizon glow + low rising sun
            glow('horizonGlow', 320, 310, 320, [(0, '#55FDBA74'), (0.55, '#24F472B6'), (1, '#00F472B6')])
            add_sun(
                512, 224, 175, 30,
                [(0, '#85FFE4B5'), (0.42, '#48FDA4AF'), (1, '#00FDBA74')],
                [(0, '#F5FFF7ED'), (0.55, '#CCFDE68A'), (1, '#00FB923C')],
                rays_alpha=0.22, ray_color='#FED7AA',
            )
        elif phase == 'dusk':
            # First evening stars emerging in the violet zenith
            add_stars(12 if kind == 'clear' else 7, max_y_frac=0.36, base_alpha=0.15, peak_alpha=0.68)
            # Deep sunset horizon aura + low setting sun
            glow('horizonGlow', 300, 312, 330, [(0, '#62FB923C'), (0.52, '#30E11D48'), (1, '#007C3AED')])
            add_sun(
                508, 220, 185, 30,
                [(0, '#88FDBA74'), (0.44, '#4CF43F5E'), (1, '#00C026D3')],
                [(0, '#F5FEF3C7'), (0.55, '#D8FB923C'), (1, '#00E11D48')],
                rays_alpha=0.2, ray_color='#FDBA74',
            )
        elif phase == 'night':
            glow('nebula', 80, 40, 200, [(0, '#306366F1'), (1, '#006366F1')])
            add_moon(540, 16)
            add_stars(26 if kind == 'clear' else 18, max_y_frac=0.68 if kind == 'clear' else 0.52)

    # --- Clouds ---
    if kind == 'partly_cloudy':
        if phase == 'day':
            cloud(0, -24, 8, 224, '#FFFFFF', 0.34, 18000)
            cloud(1, 408, 32, 192, '#F1F5F9', 0.42, 24000, True)
            cloud(2, 200, 188, 176, '#E0F2FE', 0.2, 28000)
        elif phase == 'dawn':
            cloud(0, -24, 10, 232, '#FFE4D6', 0.36, 19000)
            cloud(1, 396, 36, 198, '#FBCFE8', 0.34, 24000, True)
            cloud(2, 190, 184, 182, '#FED7AA', 0.22, 28000)
        elif phase == 'dusk':
            cloud(0, -24, 12, 232, '#FDA4AF', 0.34, 19000)
            cloud(1, 396, 36, 200, '#FDBA74', 0.32, 24000, True)
            cloud(2, 190, 184, 184, '#E9D5FF', 0.2, 28000)
        else:  # night
            cloud(0, -28, 14, 236, '#94A3B8', 0.28, 20000)
            cloud(1, 392, 40, 204, '#CBD5E1', 0.24, 25000, True)
            cloud(2, 186, 182, 188, '#64748B', 0.2, 29000)

    if kind == 'cloudy':
        if is_twilight:
            glow('horizonGlow', 300, 320, 310, [(0, '#44FB923C'), (0.6, '#22BE185D'), (1, '#001B1F36')])
            cloud(0, -32, -16, 256, '#E2C2D4', 0.30, 22000)
            cloud(1, 360, 16, 240, '#C4B5FD', 0.24, 26000, True)
            cloud(2, 150, 56, 224, '#FDBA74', 0.18, 30000)
        elif is_night:
            glow('moonWash', 520, 48, 130, [(0, '#24BAE6FD'), (1, '#00121C30')])
            cloud(0, -32, -16, 256, '#94A3B8', 0.24, 22000)
            cloud(1, 360, 16, 240, '#64748B', 0.26, 26000, True)
            cloud(2, 150, 56, 224, '#CBD5E1', 0.16, 30000)
        else:
            cloud(0, -32, -16, 256, '#E2E8F0', 0.32, 22000)
            cloud(1, 360, 16, 240, '#CBD5E1', 0.28, 26000, True)
            cloud(2, 150, 56, 224, '#F1F5F9', 0.22, 30000)

    # --- Rain & Thunderstorm ---
    if kind in ('rain', 'thunderstorm'):
        storm = kind == 'thunderstorm'
        if is_twilight:
            glow('horizonGlow', 300, 320, 290, [(0, '#36F472B6'), (1, '#00131426')])
            c0_color, c1_color, drop_color = '#94A3B8', '#C4B5FD', '#C7D2FE'
        elif storm:
            c0_color = '#64748B' if is_night else '#94A3B8'
            c1_color = '#A5B4FC' if is_night else '#CBD5E1'
            drop_color = '#BAE6FD'
        elif is_night:
            c0_color, c1_color, drop_color = '#475569', '#64748B', '#7DD3FC'
        else:
            c0_color, c1_color, drop_color = '#94A3B8', '#CBD5E1', '#93C5FD'

        cloud(0, -32 if storm else -24, -24, 288 if storm else 256, c0_color, 0.42 if storm else 0.3, 16000 if storm else 20000)
        cloud(1, 344 if storm else 360, -16, 256 if storm else 240, c1_color, 0.3 if storm else 0.24, 21000 if storm else 25000, True)
        for i in range(36 if storm else 28):
            x = (i * (2.9 if storm else 3.7) + (i % 3) * (1.2 if storm else 1.4)) % (104 if storm else 102) * 6
            y = (i * 67 % 340) - 20
            phase_frac = (y + 40) / 360
            fraction = (320 - y) / 360
            x0 = x + 18 - 60 * phase_frac
            g = group(vector, f'drop{i}', translateX=x0, translateY=y)
            length = (18 if storm else 14) + (i % 4) * (8 if storm else 7)
            alpha = (0.45 + i % 4 * 0.14) if storm else (0.35 + i % 4 * 0.15)
            path(g, f'M0,0 L1.5,0 L-5.5,{length} L-7,{length} Z', fillColor=drop_color, fillAlpha=alpha)
            duration = int(((0.38 + i % 5 * 0.08) if storm else (0.52 + i % 5 * 0.11)) * 1000)
            anim(f'drop{i}', 'translateY', y, y, duration, keys=[(0, y), (fraction, 320), (min(0.9999, fraction + 0.0001), -40), (1, y)])
            anim(f'drop{i}', 'translateX', x0, x0, duration, keys=[(0, x0), (fraction, x - 42), (min(0.9999, fraction + 0.0001), x + 18), (1, x0)])

        if storm:
            path(vector, 'M0,0 H600 V300 H0 Z', name='flash', fillColor='#4DC7D2FE', fillAlpha=0)
            g = group(vector, 'boltPosition', translateX=496, translateY=8, scaleX=0.8, scaleY=0.8)
            path(g, 'M42,0 L18,54 H36 L24,116 L62,48 H42 Z', name='bolt', fillColor='#FEF3C7', fillAlpha=0)
            keys = [(0, 0), (0.72, 0), (0.73, 0.85), (0.75, 0.15), (0.76, 0), (0.77, 0.95), (0.8, 0), (1, 0)]
            for name in ['flash', 'bolt']:
                anim(name, 'fillAlpha', 0, 0, 5500, keys=keys)

    # --- Snow ---
    if kind == 'snow':
        if is_night:
            glow('moonWash', 520, 44, 140, [(0, '#2EBAE6FD'), (1, '#00081020')])
            cloud(0, 0, -24, 256, '#94A3B8', 0.2, 28000)
        else:
            cloud(0, 0, -24, 256, '#E2E8F0', 0.22, 28000)
        for i in range(30):
            x = (i * 3.6 + i % 4 * 1.5) % 98 * 6
            y = i * 83 % 300
            fraction = (310 - y) / 320
            g = group(vector, f'flake{i}', translateX=x, translateY=y)
            path(g, circle(0, 0, (3 + i % 4 * 1.8) / 2), fillColor='#FFFFFF', fillAlpha=0.45 + i % 4 * 0.14)
            duration = int((2.8 + i % 6 * 0.7) * 1000)
            anim(f'flake{i}', 'translateY', y, y, duration, keys=[(0, y), (fraction, 310), (min(0.9999, fraction + 0.0001), -10), (1, y)])
            anim(f'flake{i}', 'translateX', x - 10, x + 14, duration // 2, True, ease=True)

    # --- Fog ---
    if kind == 'fog':
        if is_twilight:
            fog_layers = [(42, 0.12, 13000, '#80FBCFE8'), (120, 0.105, 16000, '#78FED7AA'), (260, 0.085, 19000, '#70E2E8F0')]
        elif is_night:
            glow('moonWash', 520, 40, 120, [(0, '#24BAE6FD'), (1, '#00090E1A')])
            fog_layers = [(42, 0.12, 13000, '#6694A3B8'), (120, 0.105, 16000, '#60CBD5E1'), (260, 0.085, 19000, '#5564748B')]
        else:
            fog_layers = [(42, 0.12, 13000, '#80CBD5E1'), (120, 0.105, 16000, '#78E2E8F0'), (260, 0.085, 19000, '#70F1F5F9')]
        for i, (y, scale, duration, color) in enumerate(fog_layers):
            g = group(vector, f'fog{i}', translateX=300, translateY=y, scaleX=1.1, scaleY=scale)
            p = path(g, circle(0, 0, 370), name=f'fogPaint{i}', fillAlpha=0.35)
            gradient(p, [(0, color), (0.55, color), (1, '#00CBD5E1')], (0, 0, 370))
            anim(f'fog{i}', 'translateX', 265, 335, duration // 2, True, ease=True)
            anim(f'fogPaint{i}', 'fillAlpha', 0.35, 0.65, duration // 2, True, ease=True)

    # --- Contrast-preserving readability scrim ---
    scrim = path(vector, 'M0,0 H600 V300 H0 Z')
    if cfg['bright']:
        gradient(scrim, [(0, '#2E000000'), (0.5, '#3E000000'), (1, '#82000000')], vertical=True)
    else:
        gradient(scrim, [(0, '#24000000'), (0.5, '#33000000'), (1, '#75000000')], vertical=True)

    # --- Build animated-selector wrapper ---
    selector = E.Element('animated-selector')
    node(selector, 'item', id='@+id/weather_idle', state_window_focused='false', drawable=f'@drawable/weather_{scene_name}_vector')
    node(selector, 'item', id='@+id/weather_focused', state_window_focused='true', drawable=f'@drawable/weather_{scene_name}_vector')
    transition = node(selector, 'transition', fromId='@id/weather_idle', toId='@id/weather_focused', reversible='false')
    av = node(transition, 'animated-vector', drawable=f'@drawable/weather_{scene_name}_vector')
    for name, animations in targets.items():
        target = node(av, 'target', name=name)
        attr = E.SubElement(target, f'{{{P}}}attr', {'name': 'android:animation'})
        aset = node(attr, 'set', ordering='together')
        for data in animations:
            attrs = dict(
                duration=data['duration'],
                repeatCount=-1,
                repeatMode='reverse' if data['reverse'] else 'restart',
                startOffset=data['delay'],
                interpolator='@android:interpolator/fast_out_slow_in' if data['ease'] else '@android:interpolator/linear',
            )
            if data['keys'] is None:
                node(aset, 'objectAnimator', propertyName=data['prop'], valueFrom=data['start'], valueTo=data['end'], valueType='floatType', **attrs)
            else:
                obj = node(aset, 'objectAnimator', **attrs)
                holder = node(obj, 'propertyValuesHolder', propertyName=data['prop'], valueType='floatType')
                for fraction, value in data['keys']:
                    node(holder, 'keyframe', fraction=fraction, value=value)

    for out_name, root in [(f'weather_{scene_name}_vector.xml', vector), (f'weather_{scene_name}_live.xml', selector)]:
        E.indent(root, space='    ')
        E.ElementTree(root).write(RES / 'drawable' / out_name, encoding='utf-8', xml_declaration=True)

    # Clean up any legacy experimental frame drawables if present
    for extra in [RES / 'drawable-v28' / f'weather_{scene_name}_live.xml', RES / 'drawable-nodpi-v28' / f'weather_{scene_name}_motion.webp']:
        if extra.exists():
            extra.unlink()

    print(f'{scene_name}: {len(targets)} native animated targets')
