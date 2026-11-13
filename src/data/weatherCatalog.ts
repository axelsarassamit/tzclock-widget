import { CityWeatherData, WeatherCondition } from '../types/widget'

// Comprehensive coordinates mapping for major global IANA timezones
const CITY_COORDS: Record<string, { lat: number; lon: number }> = {
  // Asia
  'Asia/Bangkok': { lat: 13.7563, lon: 100.5018 },
  'Asia/Singapore': { lat: 1.3521, lon: 103.8198 },
  'Asia/Tokyo': { lat: 35.6762, lon: 139.6503 },
  'Asia/Seoul': { lat: 37.5665, lon: 126.978 },
  'Asia/Shanghai': { lat: 31.2304, lon: 121.4737 },
  'Asia/Hong_Kong': { lat: 22.3193, lon: 114.1694 },
  'Asia/Taipei': { lat: 25.033, lon: 121.5654 },
  'Asia/Dubai': { lat: 25.2048, lon: 55.2708 },
  'Asia/Qatar': { lat: 25.2854, lon: 51.531 },
  'Asia/Riyadh': { lat: 24.7136, lon: 46.6753 },
  'Asia/Kuwait': { lat: 29.3759, lon: 47.9774 },
  'Asia/Muscat': { lat: 23.588, lon: 58.3829 },
  'Asia/Baghdad': { lat: 33.3152, lon: 44.3661 },
  'Asia/Tehran': { lat: 35.6892, lon: 51.389 },
  'Asia/Jerusalem': { lat: 31.7683, lon: 35.2137 },
  'Asia/Beirut': { lat: 33.8938, lon: 35.5018 },
  'Asia/Amman': { lat: 31.9454, lon: 35.9284 },
  'Asia/Kolkata': { lat: 22.5726, lon: 88.3639 },
  'Asia/Karachi': { lat: 24.8607, lon: 67.0011 },
  'Asia/Dhaka': { lat: 23.8103, lon: 90.4125 },
  'Asia/Colombo': { lat: 6.9271, lon: 79.8612 },
  'Asia/Kathmandu': { lat: 27.7172, lon: 85.324 },
  'Asia/Jakarta': { lat: -6.2088, lon: 106.8456 },
  'Asia/Kuala_Lumpur': { lat: 3.139, lon: 101.6869 },
  'Asia/Manila': { lat: 14.5995, lon: 120.9842 },
  'Asia/Ho_Chi_Minh': { lat: 10.8231, lon: 106.6297 },
  'Asia/Almaty': { lat: 43.222, lon: 76.8512 },
  'Asia/Tashkent': { lat: 41.2995, lon: 69.2401 },
  'Asia/Istanbul': { lat: 41.0082, lon: 28.9784 },

  // Europe
  'Europe/Stockholm': { lat: 59.3293, lon: 18.0686 },
  'Europe/London': { lat: 51.5074, lon: -0.1278 },
  'Europe/Dublin': { lat: 53.3498, lon: -6.2603 },
  'Europe/Paris': { lat: 48.8566, lon: 2.3522 },
  'Europe/Berlin': { lat: 52.52, lon: 13.405 },
  'Europe/Amsterdam': { lat: 52.3676, lon: 4.9041 },
  'Europe/Brussels': { lat: 50.8503, lon: 4.3517 },
  'Europe/Zurich': { lat: 47.3769, lon: 8.5417 },
  'Europe/Madrid': { lat: 40.4168, lon: -3.7038 },
  'Europe/Lisbon': { lat: 38.7223, lon: -9.1393 },
  'Europe/Rome': { lat: 41.9028, lon: 12.4964 },
  'Europe/Vienna': { lat: 48.2082, lon: 16.3738 },
  'Europe/Prague': { lat: 50.0755, lon: 14.4378 },
  'Europe/Warsaw': { lat: 52.2297, lon: 21.0122 },
  'Europe/Copenhagen': { lat: 55.6761, lon: 12.5683 },
  'Europe/Oslo': { lat: 59.9139, lon: 10.7522 },
  'Europe/Helsinki': { lat: 60.1699, lon: 24.9384 },
  'Europe/Athens': { lat: 37.9838, lon: 23.7275 },
  'Europe/Bucharest': { lat: 44.4268, lon: 26.1025 },
  'Europe/Budapest': { lat: 47.4979, lon: 19.0402 },
  'Europe/Kyiv': { lat: 50.4501, lon: 30.5234 },
  'Europe/Moscow': { lat: 55.7558, lon: 37.6173 },
  'Europe/Istanbul': { lat: 41.0082, lon: 28.9784 },
  'Atlantic/Reykjavik': { lat: 64.1466, lon: -21.9426 },

  // Americas
  'America/New_York': { lat: 40.7128, lon: -74.006 },
  'America/Chicago': { lat: 41.8781, lon: -87.6298 },
  'America/Denver': { lat: 39.7392, lon: -104.9903 },
  'America/Phoenix': { lat: 33.4484, lon: -112.074 },
  'America/Los_Angeles': { lat: 34.0522, lon: -118.2437 },
  'America/Anchorage': { lat: 61.2181, lon: -149.9003 },
  'America/Toronto': { lat: 43.6532, lon: -79.3832 },
  'America/Vancouver': { lat: 49.2827, lon: -123.1207 },
  'America/Halifax': { lat: 44.6488, lon: -63.5752 },
  'America/Mexico_City': { lat: 19.4326, lon: -99.1332 },
  'America/Bogota': { lat: 4.711, lon: -74.0721 },
  'America/Lima': { lat: -12.0464, lon: -77.0428 },
  'America/Santiago': { lat: -33.4489, lon: -70.6693 },
  'America/Sao_Paulo': { lat: -23.5505, lon: -46.6333 },
  'America/Buenos_Aires': { lat: -34.6037, lon: -58.3816 },
  'America/Argentina/Buenos_Aires': { lat: -34.6037, lon: -58.3816 },
  'America/Caracas': { lat: 10.4806, lon: -66.9036 },
  'America/Havana': { lat: 23.1136, lon: -82.3666 },

  // Oceania & Pacific
  'Australia/Sydney': { lat: -33.8688, lon: 151.2093 },
  'Australia/Melbourne': { lat: -37.8136, lon: 144.9631 },
  'Australia/Brisbane': { lat: -27.4705, lon: 153.026 },
  'Australia/Perth': { lat: -31.9505, lon: 115.8605 },
  'Australia/Adelaide': { lat: -34.9285, lon: 138.6007 },
  'Australia/Darwin': { lat: -12.4634, lon: 130.8456 },
  'Pacific/Auckland': { lat: -36.8485, lon: 174.7633 },
  'Pacific/Honolulu': { lat: 21.3069, lon: -157.8583 },
  'Pacific/Fiji': { lat: -18.1416, lon: 178.4419 },
  'Pacific/Guam': { lat: 13.4443, lon: 144.7937 },

  // Africa
  'Africa/Johannesburg': { lat: -26.2041, lon: 28.0473 },
  'Africa/Cairo': { lat: 30.0444, lon: 31.2357 },
  'Africa/Lagos': { lat: 6.5244, lon: 3.3792 },
  'Africa/Nairobi': { lat: -1.2921, lon: 36.8219 },
  'Africa/Casablanca': { lat: 33.5731, lon: -7.5898 },
  'Africa/Addis_Ababa': { lat: 9.032, lon: 38.7469 },

  UTC: { lat: 51.4769, lon: 0.0 },
}

const CONDITION_LABELS: Record<WeatherCondition, string> = {
  clear_day: 'Sunny & Clear',
  clear_night: 'Clear Night',
  partly_cloudy: 'Partly Cloudy',
  cloudy: 'Overcast',
  rain: 'Passing Showers',
  thunderstorm: 'Thunderstorm',
  snow: 'Light Snowfall',
  fog: 'Misty Fog',
}

export function getWeatherLabel(condition: WeatherCondition): string {
  return CONDITION_LABELS[condition] || 'Partly Cloudy'
}

function getFallbackCoords(zoneId: string): { lat: number; lon: number } {
  if (CITY_COORDS[zoneId]) return CITY_COORDS[zoneId]
  // Regional heuristic latitude estimate for unknown zones
  let hash = 0
  for (let i = 0; i < zoneId.length; i++) {
    hash = (hash * 31 + zoneId.charCodeAt(i)) | 0
  }
  const offset = (Math.abs(hash) % 15) - 7
  if (zoneId.startsWith('Europe/')) return { lat: 48 + offset, lon: 12 }
  if (zoneId.startsWith('America/')) return { lat: 36 + offset, lon: -85 }
  if (zoneId.startsWith('Australia/')) return { lat: -28 + offset * 0.5, lon: 140 }
  if (zoneId.startsWith('Africa/')) return { lat: 8 + offset, lon: 20 }
  if (zoneId.startsWith('Pacific/')) return { lat: -15 + offset, lon: 170 }
  return { lat: 22 + offset, lon: 95 }
}

/**
 * Realistic weather simulation based on city latitude, hash variance, and hour of day
 */
export function getSimulatedCityWeather(zoneId: string, date: Date = new Date()): CityWeatherData {
  const coords = getFallbackCoords(zoneId)
  const hour = getZoneHour(date, zoneId)
  const isNight = hour >= 19 || hour < 6

  // Pseudo-deterministic temperature calculation based on lat, month, & hour
  const month = date.getMonth() // 0..11
  const hemisphereSeason =
    coords.lat >= 0
      ? Math.cos(((month - 6) / 12) * Math.PI * 2) * (Math.abs(coords.lat) * 0.2)
      : -Math.cos(((month - 6) / 12) * Math.PI * 2) * (Math.abs(coords.lat) * 0.2)

  const baseLatTemp = 30 - Math.abs(coords.lat) * 0.42 + hemisphereSeason
  const diurnalCycle = Math.sin(((hour - 9) / 24) * Math.PI * 2) * 4.5

  let tempC = Math.round(baseLatTemp + diurnalCycle)
  if (tempC < -14) tempC = -14
  if (tempC > 43) tempC = 43

  const tempF = Math.round((tempC * 9) / 5 + 32)

  // Pick condition based on latitude, temp, & day/night
  let condition: WeatherCondition = 'partly_cloudy'
  if (Math.abs(coords.lat) > 48 && tempC <= 2) {
    condition = 'snow'
  } else if (Math.abs(coords.lat) < 26 && tempC >= 27) {
    condition = isNight ? 'clear_night' : 'clear_day'
  } else if (hour === 12 || hour === 13 || hour === 14 || hour === 15) {
    condition = 'clear_day'
  } else if (isNight && (hour === 21 || hour === 22 || hour === 23 || hour === 0 || hour === 1)) {
    condition = 'clear_night'
  } else if (hour % 5 === 0) {
    condition = 'rain'
  } else if (hour % 7 === 0) {
    condition = 'thunderstorm'
  } else if (hour === 6 || hour === 7) {
    condition = 'fog'
  } else if (isNight) {
    condition = 'clear_night'
  } else {
    condition = 'partly_cloudy'
  }

  return {
    tempC,
    tempF,
    condition,
    label: CONDITION_LABELS[condition],
    humidity: Math.min(95, Math.max(35, Math.round(50 + Math.abs(Math.sin(coords.lat + hour) * 35)))),
    windKmH: Math.round(6 + Math.abs(Math.sin(hour + coords.lon) * 18)),
  }
}

function getZoneHour(date: Date, zoneId: string): number {
  try {
    const str = new Intl.DateTimeFormat('en-GB', {
      timeZone: zoneId,
      hour: '2-digit',
      hour12: false,
    }).format(date)
    const parsed = parseInt(str, 10)
    if (!Number.isNaN(parsed)) {
      return parsed % 24
    }
  } catch {
    // ignore invalid zone fallback
  }
  return date.getHours()
}

// In-memory weather cache
const weatherCache = new Map<string, { data: CityWeatherData; timestamp: number }>()

/**
 * Fetch live weather from Open-Meteo API or fallback to realistic simulation
 * (Note: when the user scrubs the time simulator >45m away from real now, simulates weather for that hour)
 */
export async function fetchCityWeather(zoneId: string, date: Date = new Date()): Promise<CityWeatherData> {
  const isSimulatedTime = Math.abs(date.getTime() - Date.now()) > 45 * 60 * 1000
  if (isSimulatedTime) {
    return getSimulatedCityWeather(zoneId, date)
  }

  const cacheKey = `${zoneId}-${date.getHours()}`
  const cached = weatherCache.get(cacheKey)
  if (cached && Date.now() - cached.timestamp < 10 * 60 * 1000) {
    return cached.data
  }

  const coords = CITY_COORDS[zoneId]
  if (!coords) {
    const sim = getSimulatedCityWeather(zoneId, date)
    weatherCache.set(cacheKey, { data: sim, timestamp: Date.now() })
    return sim
  }

  try {
    const url = `https://api.open-meteo.com/v1/forecast?latitude=${coords.lat}&longitude=${coords.lon}&current=temperature_2m,relative_humidity_2m,is_day,weather_code,wind_speed_10m`
    const res = await fetch(url)
    if (!res.ok) throw new Error('Weather API error')
    const json = await res.json()
    const current = json.current || json.current_weather

    const rawTemp = current?.temperature_2m ?? current?.temperature
    if (current && typeof rawTemp === 'number') {
      const tempC = Math.round(rawTemp)
      const tempF = Math.round((tempC * 9) / 5 + 32)
      const code = current.weather_code ?? current.weathercode ?? 0
      const isNight = current.is_day === 0

      let condition: WeatherCondition = 'partly_cloudy'
      let label = 'Partly Cloudy'

      if (code === 0) {
        condition = isNight ? 'clear_night' : 'clear_day'
        label = isNight ? 'Clear Night' : 'Sunny & Clear'
      } else if (code === 1 || code === 2) {
        condition = 'partly_cloudy'
        label = 'Partly Cloudy'
      } else if (code === 3) {
        condition = 'cloudy'
        label = 'Overcast'
      } else if (code >= 45 && code <= 48) {
        condition = 'fog'
        label = 'Misty Fog'
      } else if (code >= 51 && code <= 67) {
        condition = 'rain'
        label = 'Rainy'
      } else if (code >= 71 && code <= 77) {
        condition = 'snow'
        label = 'Snowfall'
      } else if (code >= 80 && code <= 82) {
        condition = 'rain'
        label = 'Rain Showers'
      } else if (code >= 85 && code <= 86) {
        condition = 'snow'
        label = 'Snow Showers'
      } else if (code >= 95) {
        condition = 'thunderstorm'
        label = 'Thunderstorm'
      }

      const data: CityWeatherData = {
        tempC,
        tempF,
        condition,
        label,
        humidity: Math.round(current.relative_humidity_2m ?? 65),
        windKmH: Math.round(current.wind_speed_10m ?? current.windspeed ?? 10),
      }

      weatherCache.set(cacheKey, { data, timestamp: Date.now() })
      return data
    }
  } catch (err) {
    console.warn(`Live weather fetch failed for ${zoneId}, using simulation`, err)
  }

  const fallback = getSimulatedCityWeather(zoneId, date)
  weatherCache.set(cacheKey, { data: fallback, timestamp: Date.now() })
  return fallback
}

/**
 * Returns weather icon emoji or symbol
 */
export function getWeatherIcon(condition: WeatherCondition): string {
  switch (condition) {
    case 'clear_day':
      return '☀️'
    case 'clear_night':
      return '🌙'
    case 'partly_cloudy':
      return '⛅'
    case 'cloudy':
      return '☁️'
    case 'rain':
      return '🌧️'
    case 'thunderstorm':
      return '⛈️'
    case 'snow':
      return '❄️'
    case 'fog':
      return '🌫️'
  }
}

/**
 * Returns rich atmospheric CSS gradient for each weather condition
 */
export function getWeatherBackgroundCss(condition: WeatherCondition): string {
  switch (condition) {
    case 'clear_day':
      return 'linear-gradient(155deg, #164E9E 0%, #2563EB 48%, #38BDF8 100%)'
    case 'clear_night':
      return 'linear-gradient(160deg, #050814 0%, #0D1630 55%, #162244 100%)'
    case 'partly_cloudy':
      return 'linear-gradient(155deg, #1E3A5F 0%, #2B4C73 50%, #3E6087 100%)'
    case 'cloudy':
      return 'linear-gradient(155deg, #1F2937 0%, #334155 55%, #475569 100%)'
    case 'rain':
      return 'linear-gradient(165deg, #0D1729 0%, #172742 52%, #223554 100%)'
    case 'thunderstorm':
      return 'linear-gradient(165deg, #070612 0%, #16102C 55%, #231942 100%)'
    case 'snow':
      return 'linear-gradient(160deg, #1A2B45 0%, #2C4364 55%, #4A668C 100%)'
    case 'fog':
      return 'linear-gradient(160deg, #1C2636 0%, #314054 55%, #4B5B70 100%)'
  }
}
