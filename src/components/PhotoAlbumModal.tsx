import React, { useState } from 'react'
import { PhotoAlbum, PhotoItem } from '../types/widget'
import {
  X,
  Plus,
  Image as ImageIcon,
  Check,
  Upload,
  Link,
  Shuffle,
  Trash2,
  Sliders,
  Sparkles,
} from 'lucide-react'

interface PhotoAlbumModalProps {
  isOpen: boolean
  albums: PhotoAlbum[]
  currentPhotoUrl: string
  isAutoRotate: boolean
  rotateIntervalSec: number
  overlayOpacity: number
  blurLevel: number
  onSelectPhoto: (url: string) => void
  onToggleAutoRotate: (enabled: boolean) => void
  onChangeInterval: (sec: number) => void
  onChangeOverlayOpacity: (opacity: number) => void
  onChangeBlurLevel: (blur: number) => void
  onAddAlbum: (album: PhotoAlbum) => void
  onAddPhotoToAlbum: (albumId: string, photo: PhotoItem) => void
  onDeletePhoto: (albumId: string, photoId: string) => void
  onApplyToClock?: (url: string) => void
  onClose: () => void
}

export const PhotoAlbumModal: React.FC<PhotoAlbumModalProps> = ({
  isOpen,
  albums,
  currentPhotoUrl,
  isAutoRotate,
  rotateIntervalSec,
  overlayOpacity,
  blurLevel,
  onSelectPhoto,
  onToggleAutoRotate,
  onChangeInterval,
  onChangeOverlayOpacity,
  onChangeBlurLevel,
  onAddAlbum,
  onAddPhotoToAlbum,
  onDeletePhoto,
  onApplyToClock,
  onClose,
}) => {
  const [selectedAlbumId, setSelectedAlbumId] = useState<string>(albums[0]?.id || '')
  const [showAddForm, setShowAddForm] = useState(false)
  const [newAlbumTitle, setNewAlbumTitle] = useState('')
  const [newPhotoUrl, setNewPhotoUrl] = useState('')
  const [newPhotoTitle, setNewPhotoTitle] = useState('')
  const [albumSourceUrl, setAlbumSourceUrl] = useState('')
  const [importNotice, setImportNotice] = useState<string | null>(null)

  if (!isOpen) return null

  const activeAlbum = albums.find((a) => a.id === selectedAlbumId) || albums[0]

  // Handle local file upload
  const handleFileUpload = (e: React.ChangeEvent<HTMLInputElement>) => {
    const files = e.target.files
    if (!files || files.length === 0) return

    Array.from(files).forEach((file) => {
      const reader = new FileReader()
      reader.onload = (event) => {
        const dataUrl = event.target?.result as string
        if (dataUrl && activeAlbum) {
          const newPhoto: PhotoItem = {
            id: `upload-${Date.now()}-${Math.random().toString(36).substr(2, 4)}`,
            title: file.name.replace(/\.[^/.]+$/, ''),
            url: dataUrl,
            source: 'upload',
            albumName: activeAlbum.title,
          }
          onAddPhotoToAlbum(activeAlbum.id, newPhoto)
        }
      }
      reader.readAsDataURL(file)
    })
    setImportNotice(`Added ${files.length} photo(s) to ${activeAlbum?.title}`)
    setTimeout(() => setImportNotice(null), 3000)
  }

  // Handle adding custom Google Photos album link or URL
  const handleAddLink = (e: React.FormEvent) => {
    e.preventDefault()
    if (!newPhotoUrl.trim()) return

    // If adding a photo to current album
    if (activeAlbum) {
      const newPhoto: PhotoItem = {
        id: `link-${Date.now()}`,
        title: newPhotoTitle.trim() || 'Google Photos Image',
        url: newPhotoUrl.trim(),
        source: 'google_album',
        albumName: activeAlbum.title,
      }
      onAddPhotoToAlbum(activeAlbum.id, newPhoto)
      onSelectPhoto(newPhoto.url)
      setNewPhotoUrl('')
      setNewPhotoTitle('')
      setImportNotice('Photo added to album!')
      setTimeout(() => setImportNotice(null), 3000)
    }
  }

  // Handle creating a new Google Photos album
  const handleCreateAlbum = (e: React.FormEvent) => {
    e.preventDefault()
    if (!newAlbumTitle.trim()) return

    // Sample default photo if url is empty
    const cover =
      albumSourceUrl.trim() ||
      'https://images.unsplash.com/photo-1518495973542-4542c06a5843?auto=format&fit=crop&w=1200&q=80'

    const newAlbum: PhotoAlbum = {
      id: `custom-album-${Date.now()}`,
      title: newAlbumTitle.trim(),
      description: 'Custom Google Photos Album',
      coverUrl: cover,
      photos: [
        {
          id: `p-${Date.now()}`,
          title: 'Album Cover',
          url: cover,
          source: 'google_album',
          albumName: newAlbumTitle.trim(),
        },
      ],
    }

    onAddAlbum(newAlbum)
    setSelectedAlbumId(newAlbum.id)
    onSelectPhoto(cover)
    setNewAlbumTitle('')
    setAlbumSourceUrl('')
    setShowAddForm(false)
    setImportNotice(`Album "${newAlbum.title}" created!`)
    setTimeout(() => setImportNotice(null), 3000)
  }

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-3 sm:p-5 bg-black/85 backdrop-blur-md overflow-y-auto animate-in fade-in duration-150">
      <div
        className="bg-[#0D1322] border border-[#232F4A] rounded-3xl w-full max-w-4xl shadow-2xl overflow-hidden my-auto flex flex-col max-h-[90vh]"
        onClick={(e) => e.stopPropagation()}
      >
        {/* Header */}
        <div className="px-6 py-4 border-b border-[#1E2942] flex items-center justify-between">
          <div className="flex items-center gap-3">
            <div className="w-10 h-10 rounded-2xl bg-gradient-to-tr from-[#17254A] to-[#1F3C70] border border-[#354F85] flex items-center justify-center text-[#6FE7D1] shadow-lg">
              <ImageIcon size={20} />
            </div>
            <div>
              <div className="flex items-center gap-2">
                <h2 className="text-xl font-bold font-sans-labels text-[#F5F7FF] tracking-tight">
                  Google Photos Album Backgrounds
                </h2>
                <span className="text-[10px] font-semibold bg-[#6FE7D1]/15 text-[#6FE7D1] px-2 py-0.5 rounded-full border border-[#6FE7D1]/30">
                  Wallpapers & Ambient
                </span>
              </div>
              <p className="text-xs text-[#9AA6C8] mt-0.5">
                Choose curated Google Pixel collections or link your own Google Photos album
              </p>
            </div>
          </div>
          <button
            onClick={onClose}
            className="text-[#9AA6C8] hover:text-[#F5F7FF] p-2 rounded-xl hover:bg-[#1A253C] transition-colors"
          >
            <X size={20} />
          </button>
        </div>

        {/* Notice */}
        {importNotice && (
          <div className="bg-[#6FE7D1]/15 border-b border-[#6FE7D1]/30 px-6 py-2 text-xs font-semibold text-[#6FE7D1] flex items-center gap-2">
            <Check size={14} />
            <span>{importNotice}</span>
          </div>
        )}

        <div className="flex-1 overflow-y-auto p-5 sm:p-6 space-y-6">
          {/* Controls Bar: Auto-rotate, Dimming, Blur */}
          <div className="bg-[#12192A] border border-[#202C45] rounded-2xl p-4 sm:p-5 flex flex-col md:flex-row md:items-center justify-between gap-4">
            {/* Auto-rotate slideshow */}
            <div className="flex items-center gap-3">
              <button
                type="button"
                onClick={() => onToggleAutoRotate(!isAutoRotate)}
                className={`flex items-center gap-2 px-3.5 py-2 rounded-xl text-xs font-semibold border transition-all ${
                  isAutoRotate
                    ? 'bg-[#6FE7D1] text-[#090E17] border-[#6FE7D1] shadow-lg shadow-[#6FE7D1]/20'
                    : 'bg-[#18233C] text-[#9AA6C8] border-[#2A3B5E] hover:text-[#F5F7FF]'
                }`}
              >
                <Shuffle size={14} />
                <span>{isAutoRotate ? 'Slideshow Active' : 'Enable Slideshow'}</span>
              </button>

              {isAutoRotate && (
                <div className="flex items-center gap-1.5 text-xs text-[#9AA6C8]">
                  <span>Every:</span>
                  <select
                    value={rotateIntervalSec}
                    onChange={(e) => onChangeInterval(Number(e.target.value))}
                    className="bg-[#18233C] border border-[#2A3B5E] text-[#F5F7FF] text-xs rounded-lg px-2.5 py-1.5 focus:outline-none focus:border-[#6FE7D1]"
                  >
                    <option value={15}>15 seconds</option>
                    <option value={30}>30 seconds</option>
                    <option value={60}>1 minute</option>
                    <option value={300}>5 minutes</option>
                    <option value={900}>15 minutes</option>
                  </select>
                </div>
              )}
            </div>

            {/* Dimming and Blur sliders */}
            <div className="flex flex-wrap items-center gap-4 text-xs text-[#9AA6C8]">
              <div className="flex items-center gap-2">
                <Sliders size={13} />
                <span>Dim overlay:</span>
                <input
                  type="range"
                  min="0.1"
                  max="0.85"
                  step="0.05"
                  value={overlayOpacity}
                  onChange={(e) => onChangeOverlayOpacity(Number(e.target.value))}
                  className="w-24 accent-[#6FE7D1]"
                  title="Adjust background dimming for optimal text contrast"
                />
                <span className="font-mono-digits text-[11px] text-[#F5F7FF] w-8">
                  {Math.round(overlayOpacity * 100)}%
                </span>
              </div>

              <div className="flex items-center gap-2">
                <span>Blur:</span>
                <input
                  type="range"
                  min="0"
                  max="12"
                  step="1"
                  value={blurLevel}
                  onChange={(e) => onChangeBlurLevel(Number(e.target.value))}
                  className="w-20 accent-[#6FE7D1]"
                  title="Background blur amount"
                />
                <span className="font-mono-digits text-[11px] text-[#F5F7FF] w-6">
                  {blurLevel}px
                </span>
              </div>
            </div>
          </div>

          {/* Albums Strip */}
          <div className="space-y-2">
            <div className="flex items-center justify-between text-xs font-semibold text-[#9AA6C8] uppercase tracking-wider">
              <span>Photo Albums</span>
              <button
                type="button"
                onClick={() => setShowAddForm(!showAddForm)}
                className="text-[#6FE7D1] hover:underline flex items-center gap-1 font-bold lowercase tracking-normal"
              >
                <Plus size={13} />
                <span>+ new album / link</span>
              </button>
            </div>

            <div className="grid grid-cols-2 sm:grid-cols-4 gap-3">
              {albums.map((album) => {
                const isSelected = album.id === activeAlbum?.id
                return (
                  <button
                    key={album.id}
                    onClick={() => setSelectedAlbumId(album.id)}
                    className={`relative rounded-2xl p-2.5 text-left border transition-all overflow-hidden flex flex-col justify-end min-h-[90px] group ${
                      isSelected
                        ? 'border-[#6FE7D1] ring-2 ring-[#6FE7D1]/30 shadow-lg'
                        : 'border-[#222E47] hover:border-[#374970] bg-[#12192A]'
                    }`}
                  >
                    <img
                      src={album.coverUrl}
                      alt={album.title}
                      className="absolute inset-0 w-full h-full object-cover opacity-40 group-hover:opacity-55 transition-opacity"
                    />
                    <div className="absolute inset-0 bg-gradient-to-t from-[#0A0F1D] via-[#0A0F1D]/60 to-transparent" />
                    <div className="relative z-10">
                      <div className="text-xs font-bold text-[#F5F7FF] truncate">
                        {album.title}
                      </div>
                      <div className="text-[10px] text-[#9AA6C8] mt-0.5">
                        {album.photos.length} photos
                      </div>
                    </div>
                  </button>
                )
              })}
            </div>
          </div>

          {/* New Album / Photo Link Drawer */}
          {showAddForm && (
            <div className="p-4 rounded-2xl bg-[#141C2E] border border-[#273656] space-y-4 animate-in fade-in">
              <div className="flex items-center justify-between">
                <h4 className="text-sm font-bold text-[#F5F7FF] flex items-center gap-1.5">
                  <Sparkles size={15} className="text-[#6FE7D1]" />
                  <span>Connect Google Photos Album / Add Custom URL</span>
                </h4>
                <button
                  type="button"
                  onClick={() => setShowAddForm(false)}
                  className="text-xs text-[#9AA6C8] hover:text-[#F5F7FF]"
                >
                  Cancel
                </button>
              </div>

              <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                {/* Create Album */}
                <form onSubmit={handleCreateAlbum} className="space-y-2.5">
                  <div className="text-xs font-semibold text-[#6FE7D1]">Create New Album</div>
                  <input
                    type="text"
                    value={newAlbumTitle}
                    onChange={(e) => setNewAlbumTitle(e.target.value)}
                    placeholder="e.g. My Japan Trip 2026"
                    className="w-full bg-[#0D1424] border border-[#253556] rounded-xl px-3 py-2 text-xs text-[#F5F7FF] placeholder-[#5A6A8C] focus:outline-none focus:border-[#6FE7D1]"
                  />
                  <input
                    type="url"
                    value={albumSourceUrl}
                    onChange={(e) => setAlbumSourceUrl(e.target.value)}
                    placeholder="Cover Image URL or Google Photos Direct URL"
                    className="w-full bg-[#0D1424] border border-[#253556] rounded-xl px-3 py-2 text-xs text-[#F5F7FF] placeholder-[#5A6A8C] focus:outline-none focus:border-[#6FE7D1]"
                  />
                  <button
                    type="submit"
                    className="px-3.5 py-1.5 bg-[#6FE7D1] hover:bg-[#5BD6C0] text-[#0A0F1D] rounded-xl text-xs font-bold transition-colors"
                  >
                    Create Album
                  </button>
                </form>

                {/* Add Photo to Selected Album */}
                <form onSubmit={handleAddLink} className="space-y-2.5">
                  <div className="text-xs font-semibold text-[#6FE7D1]">
                    Add Image to &quot;{activeAlbum?.title}&quot;
                  </div>
                  <input
                    type="url"
                    value={newPhotoUrl}
                    onChange={(e) => setNewPhotoUrl(e.target.value)}
                    placeholder="https://... photo URL or shared photo link"
                    className="w-full bg-[#0D1424] border border-[#253556] rounded-xl px-3 py-2 text-xs text-[#F5F7FF] placeholder-[#5A6A8C] focus:outline-none focus:border-[#6FE7D1]"
                  />
                  <input
                    type="text"
                    value={newPhotoTitle}
                    onChange={(e) => setNewPhotoTitle(e.target.value)}
                    placeholder="Caption (optional)"
                    className="w-full bg-[#0D1424] border border-[#253556] rounded-xl px-3 py-2 text-xs text-[#F5F7FF] placeholder-[#5A6A8C] focus:outline-none focus:border-[#6FE7D1]"
                  />
                  <button
                    type="submit"
                    className="px-3.5 py-1.5 bg-[#1C2B47] hover:bg-[#25385C] border border-[#354B7A] text-[#F5F7FF] rounded-xl text-xs font-bold transition-colors"
                  >
                    Add Image Link
                  </button>
                </form>
              </div>
            </div>
          )}

          {/* Photos Grid of Active Album */}
          <div className="space-y-3">
            <div className="flex items-center justify-between">
              <div>
                <h3 className="text-sm font-bold text-[#F5F7FF]">{activeAlbum?.title}</h3>
                <p className="text-xs text-[#9AA6C8]">{activeAlbum?.description}</p>
              </div>

              {/* Upload photo button */}
              <label className="flex items-center gap-1.5 px-3 py-1.5 rounded-xl bg-[#1A253C] hover:bg-[#243454] border border-[#2E4166] text-xs font-semibold text-[#F5F7FF] cursor-pointer transition-colors">
                <Upload size={13} />
                <span>Upload Photos</span>
                <input
                  type="file"
                  multiple
                  accept="image/*"
                  onChange={handleFileUpload}
                  className="hidden"
                />
              </label>
            </div>

            <div className="grid grid-cols-2 sm:grid-cols-3 md:grid-cols-4 gap-3.5">
              {activeAlbum?.photos.map((photo) => {
                const isActive = currentPhotoUrl === photo.url
                return (
                  <div
                    key={photo.id}
                    onClick={() => onSelectPhoto(photo.url)}
                    className={`group relative rounded-2xl overflow-hidden aspect-video border transition-all cursor-pointer shadow-md ${
                      isActive
                        ? 'border-[#6FE7D1] ring-2 ring-[#6FE7D1]/40 scale-[1.02]'
                        : 'border-[#222E47] hover:border-[#415782]'
                    }`}
                  >
                    <img
                      src={photo.url}
                      alt={photo.title}
                      className="w-full h-full object-cover group-hover:scale-105 transition-transform duration-300"
                    />

                    {/* Gradient overlay */}
                    <div className="absolute inset-0 bg-gradient-to-t from-black/80 via-transparent to-transparent opacity-80 group-hover:opacity-100 transition-opacity" />

                    {/* Active check badge */}
                    {isActive && (
                      <div className="absolute top-2 left-2 w-6 h-6 rounded-full bg-[#6FE7D1] text-[#0A0F1D] flex items-center justify-center font-bold shadow-lg">
                        <Check size={14} strokeWidth={3} />
                      </div>
                    )}

                    {/* Photo Title */}
                    <div className="absolute bottom-2 left-2 right-16 text-[11px] font-semibold text-white truncate">
                      {photo.title}
                    </div>

                    {/* Apply to clock background button */}
                    {onApplyToClock && (
                      <button
                        type="button"
                        onClick={(e) => {
                          e.stopPropagation()
                          onApplyToClock(photo.url)
                          setImportNotice(`Set "${photo.title}" as clock background!`)
                          setTimeout(() => setImportNotice(null), 2500)
                        }}
                        className="absolute bottom-2 right-2 px-2 py-0.5 rounded-lg bg-[#6FE7D1] text-[#0A0F1D] text-[10px] font-bold opacity-0 group-hover:opacity-100 hover:scale-105 transition-all shadow-md z-10"
                        title="Set this photo as the Clock Widget theme background"
                      >
                        Set on Clock
                      </button>
                    )}

                    {/* Delete button for custom photos */}
                    {photo.source !== 'curated' && (
                      <button
                        type="button"
                        onClick={(e) => {
                          e.stopPropagation()
                          onDeletePhoto(activeAlbum.id, photo.id)
                        }}
                        className="absolute top-2 right-2 p-1 rounded-lg bg-black/60 hover:bg-red-500/80 text-white/80 hover:text-white opacity-0 group-hover:opacity-100 transition-all"
                        title="Remove photo"
                      >
                        <Trash2 size={12} />
                      </button>
                    )}
                  </div>
                )
              })}
            </div>
          </div>
        </div>

        {/* Footer */}
        <div className="px-6 py-4 border-t border-[#1E2942] bg-[#0A0F1D] flex items-center justify-between">
          <div className="text-xs text-[#8292B4] flex items-center gap-1.5">
            <Link size={13} />
            <span>Google Photos shared links & direct images supported</span>
          </div>

          <button
            onClick={onClose}
            className="px-5 py-2 text-xs font-bold bg-[#6FE7D1] hover:bg-[#5BD6C0] text-[#0A0F1D] rounded-xl shadow-lg shadow-[#6FE7D1]/15 transition-all"
          >
            Done
          </button>
        </div>
      </div>
    </div>
  )
}
