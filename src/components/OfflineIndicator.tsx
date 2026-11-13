import React from 'react'
import { useOnlineStatus } from '../hooks/useOnlineStatus'

export const OfflineIndicator: React.FC = () => {
  const isOnline = useOnlineStatus()

  if (isOnline) return null

  return (
    <div className="fixed bottom-4 left-4 z-50 flex items-center gap-2 rounded-xl bg-[#1E293B] border border-amber-500/40 px-3.5 py-2 text-xs font-medium text-amber-200 shadow-xl">
      <span className="h-2 w-2 rounded-full bg-amber-400" />
      <span>Offline Mode — Local clocks & cached weather active</span>
    </div>
  )
}
