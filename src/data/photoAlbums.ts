import { PhotoAlbum } from '../types/widget'
import bundledDefaultPhoto from '../assets/images/album_yosemite_valley_1794534701161.jpg'
import bundledFallbackPhoto from '../assets/images/album_misty_fjords_1794534701816.jpg'

export const BUNDLED_DEFAULT_PHOTO = bundledDefaultPhoto
export const BUNDLED_FALLBACK_PHOTO = bundledFallbackPhoto

export const DEFAULT_ALBUMS: PhotoAlbum[] = [
  {
    id: 'google-earth',
    title: 'Google Earth & Landscapes',
    description: 'Curated aerial and topography wallpapers inspired by Google Pixel collections',
    coverUrl: 'https://images.unsplash.com/photo-1506744038136-46273834b3fb?auto=format&fit=crop&w=1200&q=80',
    photos: [
      {
        id: 'ge-1',
        title: 'Yosemite Granite Valley at Sunset',
        url: 'https://images.unsplash.com/photo-1506744038136-46273834b3fb?auto=format&fit=crop&w=1920&q=85',
        source: 'curated',
        albumName: 'Google Earth & Landscapes',
      },
      {
        id: 'ge-2',
        title: 'Iceland Volcanic Sand & Fjords',
        url: 'https://images.unsplash.com/photo-1470071459604-3b5ec3a7fe05?auto=format&fit=crop&w=1920&q=85',
        source: 'curated',
        albumName: 'Google Earth & Landscapes',
      },
      {
        id: 'ge-3',
        title: 'Sahara Dune Shadows',
        url: 'https://images.unsplash.com/photo-1509316975850-ff9c5deb0cd9?auto=format&fit=crop&w=1920&q=85',
        source: 'curated',
        albumName: 'Google Earth & Landscapes',
      },
      {
        id: 'ge-4',
        title: 'Pacific Coastline Azure Waters',
        url: 'https://images.unsplash.com/photo-1507525428034-b723cf961d3e?auto=format&fit=crop&w=1920&q=85',
        source: 'curated',
        albumName: 'Google Earth & Landscapes',
      },
    ],
  },
  {
    id: 'city-lights',
    title: 'City Lights & Skylines',
    description: 'Tokyo, London, Stockholm, and New York at blue hour and night',
    coverUrl: 'https://images.unsplash.com/photo-1503899036084-c55cdd92da26?auto=format&fit=crop&w=1200&q=80',
    photos: [
      {
        id: 'city-1',
        title: 'Tokyo Neon Twilight',
        url: 'https://images.unsplash.com/photo-1503899036084-c55cdd92da26?auto=format&fit=crop&w=1920&q=85',
        source: 'curated',
        albumName: 'City Lights & Skylines',
      },
      {
        id: 'city-2',
        title: 'London Tower Bridge at Dusk',
        url: 'https://images.unsplash.com/photo-1513635269975-59663e0ac1ad?auto=format&fit=crop&w=1920&q=85',
        source: 'curated',
        albumName: 'City Lights & Skylines',
      },
      {
        id: 'city-3',
        title: 'Stockholm Waterfront Reflections',
        url: 'https://images.unsplash.com/photo-1509356843151-3e7d96241e11?auto=format&fit=crop&w=1920&q=85',
        source: 'curated',
        albumName: 'City Lights & Skylines',
      },
      {
        id: 'city-4',
        title: 'New York Manhattan Skyline',
        url: 'https://images.unsplash.com/photo-1496442226666-8d4d0e62e6e9?auto=format&fit=crop&w=1920&q=85',
        source: 'curated',
        albumName: 'City Lights & Skylines',
      },
    ],
  },
  {
    id: 'aurora-night',
    title: 'Aurora & Cosmic Skies',
    description: 'Bioluminescent auroras and starry night skies',
    coverUrl: 'https://images.unsplash.com/photo-1531366936337-7c912a4589a7?auto=format&fit=crop&w=1200&q=80',
    photos: [
      {
        id: 'aur-1',
        title: 'Tromsø Northern Lights',
        url: 'https://images.unsplash.com/photo-1531366936337-7c912a4589a7?auto=format&fit=crop&w=1920&q=85',
        source: 'curated',
        albumName: 'Aurora & Cosmic Skies',
      },
      {
        id: 'aur-2',
        title: 'Milky Way Galaxy over Pine Forest',
        url: 'https://images.unsplash.com/photo-1506703719100-a0f3a48c0f86?auto=format&fit=crop&w=1920&q=85',
        source: 'curated',
        albumName: 'Aurora & Cosmic Skies',
      },
      {
        id: 'aur-3',
        title: 'Lofoten Emerald Night',
        url: 'https://images.unsplash.com/photo-1517411032315-54ef2cb783bb?auto=format&fit=crop&w=1920&q=85',
        source: 'curated',
        albumName: 'Aurora & Cosmic Skies',
      },
    ],
  },
  {
    id: 'minimalist-nature',
    title: 'Minimalist & Calm',
    description: 'Subtle fog, quiet ocean waves, and gentle architectural tones',
    coverUrl: 'https://images.unsplash.com/photo-1499346030926-9a72daac6c63?auto=format&fit=crop&w=1200&q=80',
    photos: [
      {
        id: 'min-1',
        title: 'Misty Pine Ridge',
        url: 'https://images.unsplash.com/photo-1499346030926-9a72daac6c63?auto=format&fit=crop&w=1920&q=85',
        source: 'curated',
        albumName: 'Minimalist & Calm',
      },
      {
        id: 'min-2',
        title: 'Quiet Shoreline at Foggy Sunrise',
        url: 'https://images.unsplash.com/photo-1476514525535-07fb3b4ae5f1?auto=format&fit=crop&w=1920&q=85',
        source: 'curated',
        albumName: 'Minimalist & Calm',
      },
    ],
  },
]

const ALBUM_STORAGE_KEY = 'tzclock_custom_photo_albums_v1'

export function loadCustomAlbums(): PhotoAlbum[] {
  try {
    const raw = localStorage.getItem(ALBUM_STORAGE_KEY)
    if (raw) {
      const parsed = JSON.parse(raw)
      if (Array.isArray(parsed) && parsed.length > 0) {
        return parsed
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
