import { CityWeatherData, WeatherCondition } from '../types/widget'

// Standard coordinates mapping for quick picks
const CITY_COORDS: Record<string, { lat: number; lon: number }> = {
  'Asia/Bangkok': { lat: 13.7563, lon: 100.5018 },
  'Asia/Singapore': { lat: 1.3521, lon: 103.8198 },
  'Asia/Tokyo': { lat: 35.6762, lon: 139.6503 },
  'Asia/Seoul': { lat: 37.5665, lon: 126.978 },
  'Asia/Shanghai': { lat: 31.2304, lon: 121.4737 },
  'Asia/Hong_Kong': { lat: 22.3193, lon: 114.1694 },
  'Asia/Dubai': { lat: 25.2048, lon: 55.2708 },
  'Asia/Kolkata': { lat: 22.5726, lon: 88.3639 },
  'Asia/Jakarta': { lat: -6.2088, lon: 106.8456 },
  'Asia/Manila': { lat: 14.5995, lon: 120.9842 },
  'Asia/Qatar': { lat: 25.2854, lon: 51.531 },
  'Australia/Sydney': { lat: -33.8688, lon: 151.2093 },
  'Australia/Brisbane': { lat: -27.4705, lon: 153.026 },
  'Pacific/Auckland': { lat: -36.8485, lon: 174.7633 },
  'Europe/Stockholm': { lat: 59.3293, lon: 18.0686 },
  'Europe/London': { lat: 51.5074, lon: -0.1278 },
  'Europe/Paris': { lat: 48.8566, lon: 2.3522 },
  'Europe/Berlin': { lat: 52.52, lon: 13.405 },
  'Europe/Moscow': { lat: 55.7558, lon: 37.6173 },
  'America/New_York': { lat: 40.7128, lon: -74.006 },
  'America/Chicago': { lat: 41.8781, lon: -87.6298 },
  'America/Los_Angeles': { lat: 34.0522, lon: -118.2437 },
  'America/Sao_Paulo': { lat: -23.5505, lon: -46.6333 },
  'Africa/Johannesburg': { lat: -26.2041, lon: 28.0473 },
  UTC: { lat: 51.4769, lon: 0.0 },
}

export const WEATHER_LABELS: Record<WeatherCondition, string> = {
  clear_day: 'Sunny & Clear',
  clear_night: 'Clear Night',
  partly_cloudy: 'Partly Cloudy',
  cloudy: 'Overcast',
  rain: 'Passing Showers',
  thunderstorm: 'Thunderstorm',
  snow: 'Light Snowfall',
  fog: 'Misty Fog',
}

/**
 * Fallback realistic weather calculation based on city latitude and hour of day
 */
export function getSimulatedCityWeather(zoneId: string, date: Date = new Date()): CityWeatherData {
  const coords = CITY_COORDS[zoneId] || { lat: 20, lon: 0 }
  const isNight = isZoneNightTime(date, zoneId)

  // Pseudo-deterministic temperature calculation based on lat & hour
  const latFactor = 32 - Math.abs(coords.lat) * 0.38
  const hour = getZoneHour(date, zoneId)
  const diurnalCycle = Math.sin(((hour - 8) / 24) * Math.PI * 2) * 4

  let tempC = Math.round(latFactor + diurnalCycle)
  if (tempC < -10) tempC = -10
  if (tempC > 42) tempC = 42

  const tempF = Math.round((tempC * 9) / 5 + 32)

  // Pick condition based on latitude & day/night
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

  return {
    tempC,
    tempF,
    condition,
    label: WEATHER_LABELS[condition],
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

// In-memory weather cache
const weatherCache = new Map<string, { data: CityWeatherData; timestamp: number }>()

/**
 * Fetch live weather from Open-Meteo API or fallback to realistic simulation
 */
export async function fetchCityWeather(zoneId: string, date: Date = new Date()): Promise<CityWeatherData> {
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
    const url = `https://api.open-meteo.com/v1/forecast?latitude=${coords.lat}&longitude=${coords.lon}&current_weather=true`
    const res = await fetch(url)
    if (!res.ok) throw new Error('Weather API error')
    const json = await res.json()
    const current = json.current_weather

    if (current && typeof current.temperature === 'number') {
      const tempC = Math.round(current.temperature)
      const tempF = Math.round((tempC * 9) / 5 + 32)
      const code = current.weathercode || 0
      const isNight = current.is_day === 0

      let condition: WeatherCondition = 'partly_cloudy'
      let label = 'Partly Cloudy'

      if (code === 0) {
        condition = isNight ? 'clear_night' : 'clear_day'
        label = isNight ? 'Clear Night' : 'Sunny'
      } else if (code === 1 || code === 2) {
        condition = 'partly_cloudy'
        label = 'Partly Cloudy'
      } else if (code === 3) {
        condition = 'cloudy'
        label = 'Overcast'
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
        humidity: 65,
        windKmH: Math.round(current.windspeed || 10),
      }

      weatherCache.set(cacheKey, { data, timestamp: Date.now() })
      return data
    }
  } catch (err) {
    console.warn(`Live weather fetch failed for ${zoneId}, using realistic simulation`, err)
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
 * Returns CSS gradient for weather condition visual background
 */
export function getWeatherBackgroundCss(condition: WeatherCondition): string {
  switch (condition) {
    case 'clear_day':
      return 'linear-gradient(155deg, #0D4782 0%, #1B6EC2 50%, #48A3E8 100%)'
    case 'clear_night':
      return 'linear-gradient(155deg, #040712 0%, #0A1128 52%, #172347 100%)'
    case 'partly_cloudy':
      return 'linear-gradient(155deg, #1B3B61 0%, #315982 55%, #567B9C 100%)'
    case 'cloudy':
      return 'linear-gradient(155deg, #212C3B 0%, #344154 55%, #465468 100%)'
    case 'rain':
      return 'linear-gradient(155deg, #0C1524 0%, #17273E 52%, #243852 100%)'
    case 'thunderstorm':
      return 'linear-gradient(155deg, #070514 0%, #140F2B 52%, #211842 100%)'
    case 'snow':
      return 'linear-gradient(155deg, #192638 0%, #2D425C 55%, #4B6584 100%)'
    case 'fog':
      return 'linear-gradient(155deg, #1A2431 0%, #2F3D4D 52%, #475769 100%)'
  }
}
