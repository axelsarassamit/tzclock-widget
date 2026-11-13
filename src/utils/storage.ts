import { WidgetInstance } from '../types/widget'
import { DEFAULT_STYLE_ID } from '../data/widgetStyles'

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
    showDate: true,
    dateFormat: 'weekdayDate',
    showWeather: true,
    tempUnit: 'C',
    simulatedCondition: 'auto',
  }
}

export function loadWidgets(): WidgetInstance[] {
  try {
    const raw = localStorage.getItem(STORAGE_KEY)
    if (raw) {
      const parsed = JSON.parse(raw)
      if (Array.isArray(parsed) && parsed.length > 0) {
        return parsed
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
