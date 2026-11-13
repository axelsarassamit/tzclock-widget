import { WidgetInstance } from '../types/widget'
import { DEFAULT_STYLE_ID, WIDGET_STYLES } from '../data/widgetStyles'
import { BUNDLED_DEFAULT_PHOTO } from '../data/photoAlbums'

const STORAGE_KEY = 'tzclock_widgets_v1'

export const DEFAULT_SLOTS: [string | null, string | null, string | null, string | null, string | null] = [
  null, // Slot 0: null = Local phone/browser time
  'Europe/Stockholm',
  'Asia/Qatar',
  'Asia/Singapore',
  'Australia/Brisbane',
]

export function createDefaultWidget(id = '1'): WidgetInstance {
  return {
    id,
    kind: 'wide_4x2',
    style: DEFAULT_STYLE_ID,
    slots: [...DEFAULT_SLOTS],
    isInitialized: true,
    use24Hour: true,
    showDate: true,
    dateFormat: 'weekdayDate',
    tempUnit: 'C',
    simulatedCondition: 'auto',
  }
}

function sanitizeWidgets(parsed: WidgetInstance[]): WidgetInstance[] {
  return parsed.map((w) => {
    const validStyle = WIDGET_STYLES[w.style] ? w.style : 'photo'
    const photoUrl =
      w.photoUrl && w.photoUrl.includes('images.unsplash.com')
        ? BUNDLED_DEFAULT_PHOTO
        : w.photoUrl
    return {
      ...w,
      style: validStyle,
      use24Hour: w.use24Hour !== false,
      photoUrl,
    }
  })
}

export function loadWidgets(): WidgetInstance[] {
  try {
    const raw = localStorage.getItem(STORAGE_KEY)
    if (raw) {
      const parsed = JSON.parse(raw)
      if (Array.isArray(parsed) && parsed.length > 0) {
        return sanitizeWidgets(parsed)
      }
    }
  } catch (err) {
    console.error('Failed to load tzclock widgets from localStorage', err)
  }
  const defaultList = [createDefaultWidget('1')]
  saveWidgets(defaultList)
  return defaultList
}

export function saveWidgets(widgets: WidgetInstance[]): void {
  try {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(widgets))
  } catch (err) {
    console.error('Failed to save tzclock widgets to localStorage', err)
  }
}
