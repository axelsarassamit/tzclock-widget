import { CityWeatherData, WeatherCondition } from '../types/widget'
import { getShortLabel } from './zoneCatalog'

// Expanded coordinates mapping for global timezones
const CITY_COORDS: Record<string, { lat: number; lon: number }> = {
  'Africa/Abidjan': { lat: 5.36, lon: -4.0083 },
  'Africa/Accra': { lat: 5.6037, lon: -0.187 },
  'Africa/Addis_Ababa': { lat: 9.032, lon: 38.7469 },
  'Africa/Algiers': { lat: 36.7538, lon: 3.0588 },
  'Africa/Cairo': { lat: 30.0444, lon: 31.2357 },
  'Africa/Casablanca': { lat: 33.5731, lon: -7.5898 },
  'Africa/Johannesburg': { lat: -26.2041, lon: 28.0473 },
  'Africa/Lagos': { lat: 6.5244, lon: 3.3792 },
  'Africa/Nairobi': { lat: -1.2921, lon: 36.8219 },
  'America/Anchorage': { lat: 61.2181, lon: -149.9003 },
  'America/Bogota': { lat: 4.711, lon: -74.0721 },
  'America/Buenos_Aires': { lat: -34.6037, lon: -58.3816 },
  'America/Caracas': { lat: 10.4806, lon: -66.9036 },
  'America/Chicago': { lat: 41.8781, lon: -87.6298 },
  'America/Denver': { lat: 39.7392, lon: -104.9903 },
  'America/Halifax': { lat: 44.6488, lon: -63.5752 },
  'America/Havana': { lat: 23.1136, lon: -82.3666 },
  'America/Lima': { lat: -12.0464, lon: -77.0428 },
  'America/Los_Angeles': { lat: 34.0522, lon: -118.2437 },
  'America/Mexico_City': { lat: 19.4326, lon: -99.1332 },
  'America/New_York': { lat: 40.7128, lon: -74.006 },
  'America/Phoenix': { lat: 33.4484, lon: -112.074 },
  'America/Santiago': { lat: -33.4489, lon: -70.6693 },
  'America/Sao_Paulo': { lat: -23.5505, lon: -46.6333 },
  'America/Toronto': { lat: 43.6532, lon: -79.3832 },
  'America/Vancouver': { lat: 49.2827, lon: -123.1207 },
  'Asia/Bangkok': { lat: 13.7563, lon: 100.5018 },
  'Asia/Colombo': { lat: 6.9271, lon: 79.8612 },
  'Asia/Dhaka': { lat: 23.8103, lon: 90.4125 },
  'Asia/Dubai': { lat: 25.2048, lon: 55.2708 },
  'Asia/Hong_Kong': { lat: 22.3193, lon: 114.1694 },
  'Asia/Istanbul': { lat: 41.0082, lon: 28.9784 },
  'Asia/Jakarta': { lat: -6.2088, lon: 106.8456 },
  'Asia/Jerusalem': { lat: 31.7683, lon: 35.2137 },
  'Asia/Karachi': { lat: 24.8607, lon: 67.0011 },
  'Asia/Kolkata': { lat: 22.5726, lon: 88.3639 },
  'Asia/Kuala_Lumpur': { lat: 3.139, lon: 101.6869 },
  'Asia/Kuwait': { lat: 29.3759, lon: 47.9774 },
  'Asia/Manila': { lat: 14.5995, lon: 120.9842 },
  'Asia/Qatar': { lat: 25.2854, lon: 51.531 },
  'Asia/Riyadh': { lat: 24.7136, lon: 46.6753 },
  'Asia/Seoul': { lat: 37.5665, lon: 126.978 },
  'Asia/Shanghai': { lat: 31.2304, lon: 121.4737 },
  'Asia/Singapore': { lat: 1.3521, lon: 103.8198 },
  'Asia/Taipei': { lat: 25.033, lon: 121.5654 },
  'Asia/Tehran': { lat: 35.6892, lon: 51.389 },
  'Asia/Tokyo': { lat: 35.6762, lon: 139.6503 },
  'Atlantic/Reykjavik': { lat: 64.1466, lon: -21.9426 },
  'Australia/Adelaide': { lat: -34.9285, lon: 138.6007 },
  'Australia/Brisbane': { lat: -27.4705, lon: 153.026 },
  'Australia/Darwin': { lat: -12.4634, lon: 130.8456 },
  'Australia/Melbourne': { lat: -37.8136, lon: 144.9631 },
  'Australia/Perth': { lat: -31.9505, lon: 115.8605 },
  'Australia/Sydney': { lat: -33.8688, lon: 151.2093 },
  'Europe/Amsterdam': { lat: 52.3676, lon: 4.9041 },
  'Europe/Athens': { lat: 37.9838, lon: 23.7275 },
  'Europe/Berlin': { lat: 52.52, lon: 13.405 },
  'Europe/Brussels': { lat: 50.8503, lon: 4.3517 },
  'Europe/Copenhagen': { lat: 55.6761, lon: 12.5683 },
  'Europe/Dublin': { lat: 53.3498, lon: -6.2603 },
  'Europe/Helsinki': { lat: 60.1699, lon: 24.9384 },
  'Europe/Kyiv': { lat: 50.4501, lon: 30.5234 },
  'Europe/Lisbon': { lat: 38.7223, lon: -9.1393 },
  'Europe/London': { lat: 51.5074, lon: -0.1278 },
  'Europe/Madrid': { lat: 40.4168, lon: -3.7038 },
  'Europe/Moscow': { lat: 55.7558, lon: 37.6173 },
  'Europe/Oslo': { lat: 59.9139, lon: 10.7522 },
  'Europe/Paris': { lat: 48.8566, lon: 2.3522 },
  'Europe/Prague': { lat: 50.0755, lon: 14.4378 },
  'Europe/Rome': { lat: 41.9028, lon: 12.4964 },
  'Europe/Stockholm': { lat: 59.3293, lon: 18.0686 },
  'Europe/Vienna': { lat: 48.2082, lon: 16.3738 },
  'Europe/Warsaw': { lat: 52.2297, lon: 21.0122 },
  'Europe/Zurich': { lat: 47.3769, lon: 8.5417 },
  'Pacific/Auckland': { lat: -36.8485, lon: 174.7633 },
  'Pacific/Honolulu': { lat: 21.3069, lon: -157.8583 },
  UTC: { lat: 51.4769, lon: 0.0 },
}

const resolvedCoordsCache = new Map<string, { lat: number; lon: number }>()

async function resolveCoords(zoneId: string): Promise<{ lat: number; lon: number } | null> {
  if (CITY_COORDS[zoneId]) return CITY_COORDS[zoneId]
  if (resolvedCoordsCache.has(zoneId)) return resolvedCoordsCache.get(zoneId) || null

  const cityName = getShortLabel(zoneId)
  if (!cityName || cityName === 'UTC') return CITY_COORDS.UTC

  try {
    const geoRes = await fetch(
      `https://geocoding-api.open-meteo.com/v1/search?name=${encodeURIComponent(cityName)}&count=1&language=en&format=json`
    )
    if (geoRes.ok) {
      const geoJson = await geoRes.json()
      const first = geoJson?.results?.[0]
      if (first && typeof first.latitude === 'number' && typeof first.longitude === 'number') {
        const coords = { lat: first.latitude, lon: first.longitude }
        resolvedCoordsCache.set(zoneId, coords)
        return coords
      }
    }
  } catch {
    // Fallback below
  }
  return null
}

/**
 * Fallback offline weather calculation based on city latitude and hour of day
 */
export function getSimulatedCityWeather(zoneId: string, date: Date = new Date()): CityWeatherData {
  const coords = CITY_COORDS[zoneId] || resolvedCoordsCache.get(zoneId) || { lat: 25, lon: 0 }
  const isNight = isZoneNightTime(date, zoneId)

  const latFactor = 32 - Math.abs(coords.lat) * 0.38
  const hour = getZoneHour(date, zoneId)
  const diurnalCycle = Math.sin(((hour - 8) / 24) * Math.PI * 2) * 4

  let tempC = Math.round(latFactor + diurnalCycle)
  if (tempC < -10) tempC = -10
  if (tempC > 42) tempC = 42

  const tempF = Math.round((tempC * 9) / 5 + 32)

  let condition: WeatherCondition = 'partly_cloudy'
  if (coords.lat > 50 && tempC <= 1) {
    condition = 'snow'
  } else if (coords.lat < 25 && tempC > 28) {
    condition = isNight ? 'clear_night' : 'clear_day'
  } else if (hour === 14 || hour === 15) {
    condition = 'clear_day'
  } else if (hour === 22 || hour === 23 || hour === 1) {
    condition = 'clear_night'
  } else if (hour % 5 === 0) {
    condition = 'rain'
  } else if (hour % 7 === 0) {
    condition = 'thunderstorm'
  } else if (isNight) {
    condition = 'clear_night'
  } else {
    condition = 'partly_cloudy'
  }

  const labels: Record<WeatherCondition, string> = {
    clear_day: 'Sunny & Clear',
    clear_night: 'Clear Night',
    partly_cloudy: 'Partly Cloudy',
    cloudy: 'Overcast',
    rain: 'Passing Showers',
    thunderstorm: 'Thunderstorm',
    snow: 'Light Snowfall',
    fog: 'Misty Fog',
  }

  return {
    tempC,
    tempF,
    condition,
    label: labels[condition],
    humidity: Math.min(95, Math.max(35, Math.abs(Math.round(coords.lat * 1.2)))),
    windKmH: Math.round(8 + Math.abs(Math.sin(hour) * 16)),
  }
}

function getZoneHour(date: Date, zoneId: string): number {
  try {
    const str = new Intl.DateTimeFormat('en-US', {
      timeZone: zoneId,
      hour: 'numeric',
      hour12: false,
    }).format(date)
    return parseInt(str, 10) || date.getHours()
  } catch {
    return date.getHours()
  }
}

function isZoneNightTime(date: Date, zoneId: string): boolean {
  const h = getZoneHour(date, zoneId)
  return h >= 19 || h < 6
}

const weatherCache = new Map<string, { data: CityWeatherData; timestamp: number }>()

/**
 * Fetch live weather from Open-Meteo API with 10-minute cache & offline fallback
 */
export async function fetchCityWeather(
  zoneId: string,
  date: Date = new Date(),
  forceRefresh = false
): Promise<CityWeatherData> {
  const cacheKey = `${zoneId}-${date.getHours()}`
  const cached = weatherCache.get(cacheKey)
  if (!forceRefresh && cached && Date.now() - cached.timestamp < 10 * 60 * 1000) {
    return cached.data
  }

  const coords = await resolveCoords(zoneId)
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
    const current = json.current

    if (current && typeof current.temperature_2m === 'number') {
      const tempC = Math.round(current.temperature_2m)
      const tempF = Math.round((tempC * 9) / 5 + 32)
      const code = current.weather_code ?? 0
      const isNight = current.is_day === 0

      let condition: WeatherCondition = 'partly_cloudy'
      let label = 'Partly Cloudy'

      if (code === 0) {
        condition = isNight ? 'clear_night' : 'clear_day'
        label = isNight ? 'Clear Night' : 'Sunny'
      } else if (code >= 1 && code <= 3) {
        condition = code === 3 ? 'cloudy' : 'partly_cloudy'
        label = code === 3 ? 'Overcast' : 'Partly Cloudy'
      } else if (code >= 45 && code <= 48) {
        condition = 'fog'
        label = 'Foggy'
      } else if (code >= 51 && code <= 67) {
        condition = 'rain'
        label = 'Rainy'
      } else if (code >= 71 && code <= 77) {
        condition = 'snow'
        label = 'Snow'
      } else if (code >= 80 && code <= 82) {
        condition = 'rain'
        label = 'Rain Showers'
      } else if (code >= 95) {
        condition = 'thunderstorm'
        label = 'Thunderstorm'
      }

      const data: CityWeatherData = {
        tempC,
        tempF,
        condition,
        label,
        humidity: Math.round(current.relative_humidity_2m ?? 60),
        windKmH: Math.round(current.wind_speed_10m ?? 10),
      }

      weatherCache.set(cacheKey, { data, timestamp: Date.now() })
      return data
    }
  } catch (err) {
    console.warn(`Live weather fetch failed for ${zoneId}, using offline estimate`, err)
  }

  const fallback = getSimulatedCityWeather(zoneId, date)
  weatherCache.set(cacheKey, { data: fallback, timestamp: Date.now() })
  return fallback
}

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

export function getWeatherBackgroundCss(condition: WeatherCondition): string {
  switch (condition) {
    case 'clear_day':
      return 'linear-gradient(135deg, #1E3A8A 0%, #3B82F6 50%, #60A5FA 100%)'
    case 'clear_night':
      return 'linear-gradient(135deg, #090D16 0%, #111827 50%, #1F2937 100%)'
    case 'partly_cloudy':
      return 'linear-gradient(135deg, #1F2937 0%, #374151 50%, #4B5563 100%)'
    case 'cloudy':
      return 'linear-gradient(135deg, #1E293B 0%, #334155 50%, #475569 100%)'
    case 'rain':
      return 'linear-gradient(135deg, #0F172A 0%, #1E293B 50%, #334155 100%)'
    case 'thunderstorm':
      return 'linear-gradient(135deg, #090514 0%, #1A102F 50%, #2A1B4E 100%)'
    case 'snow':
      return 'linear-gradient(135deg, #1E293B 0%, #384A66 50%, #64748B 100%)'
    case 'fog':
      return 'linear-gradient(135deg, #182234 0%, #2D3A52 100%)'
  }
}
