import { PhotoAlbum } from '../types/widget'
import yosemiteValleyImg from '../assets/images/album_yosemite_valley_1794534701161.jpg'
import tokyoTwilightImg from '../assets/images/album_tokyo_twilight_1794534701584.jpg'
import auroraNightImg from '../assets/images/album_aurora_night_1794534701859.jpg'
import mistyFjordsImg from '../assets/images/album_misty_fjords_1794534701816.jpg'

export const BUNDLED_DEFAULT_PHOTO = yosemiteValleyImg
export const BUNDLED_FALLBACK_PHOTO = mistyFjordsImg

export const DEFAULT_ALBUMS: PhotoAlbum[] = [
  {
    id: 'google-earth',
    title: 'Google Earth & Landscapes',
    description: 'Curated aerial and topography wallpapers stored offline for clock backgrounds',
    coverUrl: yosemiteValleyImg,
    photos: [
      {
        id: 'ge-1',
        title: 'Yosemite Granite Valley at Twilight',
        url: yosemiteValleyImg,
        source: 'curated',
        albumName: 'Google Earth & Landscapes',
      },
      {
        id: 'ge-2',
        title: 'Misty Nordic Fjords at Dawn',
        url: mistyFjordsImg,
        source: 'curated',
        albumName: 'Google Earth & Landscapes',
      },
      {
        id: 'ge-3',
        title: 'Tromsø Aurora Ridge',
        url: auroraNightImg,
        source: 'curated',
        albumName: 'Google Earth & Landscapes',
      },
      {
        id: 'ge-4',
        title: 'Tokyo Harbor Skyline',
        url: tokyoTwilightImg,
        source: 'curated',
        albumName: 'Google Earth & Landscapes',
      },
    ],
  },
  {
    id: 'city-lights',
    title: 'City Lights & Skylines',
    description: 'Blue-hour metropolitan views tuned for high clock legibility',
    coverUrl: tokyoTwilightImg,
    photos: [
      {
        id: 'city-1',
        title: 'Tokyo Bay Blue Hour',
        url: tokyoTwilightImg,
        source: 'curated',
        albumName: 'City Lights & Skylines',
      },
      {
        id: 'city-2',
        title: 'Granite Valley Horizon',
        url: yosemiteValleyImg,
        source: 'curated',
        albumName: 'City Lights & Skylines',
      },
    ],
  },
  {
    id: 'aurora-night',
    title: 'Aurora & Cosmic Skies',
    description: 'Bioluminescent northern lights and starry Arctic nights',
    coverUrl: auroraNightImg,
    photos: [
      {
        id: 'aur-1',
        title: 'Lofoten Emerald Aurora',
        url: auroraNightImg,
        source: 'curated',
        albumName: 'Aurora & Cosmic Skies',
      },
      {
        id: 'aur-2',
        title: 'Fjord Dusk Silhouette',
        url: mistyFjordsImg,
        source: 'curated',
        albumName: 'Aurora & Cosmic Skies',
      },
    ],
  },
  {
    id: 'minimalist-nature',
    title: 'Minimalist & Calm',
    description: 'Subtle fog and quiet ocean silhouettes with clean negative space',
    coverUrl: mistyFjordsImg,
    photos: [
      {
        id: 'min-1',
        title: 'Misty Coastal Dawn',
        url: mistyFjordsImg,
        source: 'curated',
        albumName: 'Minimalist & Calm',
      },
      {
        id: 'min-2',
        title: 'Yosemite Dusk Silence',
        url: yosemiteValleyImg,
        source: 'curated',
        albumName: 'Minimalist & Calm',
      },
    ],
  },
]

const ALBUM_STORAGE_KEY = 'tzclock_custom_photo_albums_v1'

/**
 * Migrate any old external Unsplash URLs saved in localStorage to bundled offline assets
 */
function sanitizeAlbums(parsed: PhotoAlbum[]): PhotoAlbum[] {
  const defaultById = new Map(DEFAULT_ALBUMS.map((a) => [a.id, a]))
  return parsed.map((album) => {
    const def = defaultById.get(album.id)
    const sanitizedPhotos = album.photos.map((p, idx) => {
      if (p.url.includes('images.unsplash.com')) {
        const fallback = def?.photos[idx % (def?.photos.length || 1)]?.url || BUNDLED_DEFAULT_PHOTO
        return { ...p, url: fallback }
      }
      return p
    })
    const coverUrl = album.coverUrl.includes('images.unsplash.com')
      ? def?.coverUrl || sanitizedPhotos[0]?.url || BUNDLED_DEFAULT_PHOTO
      : album.coverUrl
    return {
      ...album,
      coverUrl,
      photos: sanitizedPhotos,
    }
  })
}

export function loadCustomAlbums(): PhotoAlbum[] {
  try {
    const raw = localStorage.getItem(ALBUM_STORAGE_KEY)
    if (raw) {
      const parsed = JSON.parse(raw)
      if (Array.isArray(parsed) && parsed.length > 0) {
        return sanitizeAlbums(parsed)
      }
    }
  } catch (err) {
    console.error('Failed to load custom albums from storage', err)
  }
  return DEFAULT_ALBUMS
}

export function saveCustomAlbums(albums: PhotoAlbum[]): void {
  try {
    localStorage.setItem(ALBUM_STORAGE_KEY, JSON.stringify(albums))
  } catch (err) {
    console.error('Failed to save custom albums to storage', err)
  }
}
