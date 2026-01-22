import { useState, useEffect, useRef } from 'react'
import { 
  Download, 
  Star, 
  Share2, 
  Trash2, 
  Pencil, 
  FolderInput,
  Link,
  Copy,
  ExternalLink
} from 'lucide-react'
import { filesAPI, foldersAPI, sharesAPI } from '../services/api'
import toast from 'react-hot-toast'

const ContextMenu = ({ x, y, item, type, onClose, onRefresh }) => {
  const menuRef = useRef(null)
  const [showRename, setShowRename] = useState(false)
  const [newName, setNewName] = useState(item.name)
  const [showShare, setShowShare] = useState(false)
  const [shareEmail, setShareEmail] = useState('')
  const [sharePermission, setSharePermission] = useState('READ')

  // Adjust position if menu goes off screen
  useEffect(() => {
    if (menuRef.current) {
      const rect = menuRef.current.getBoundingClientRect()
      const menu = menuRef.current

      if (rect.right > window.innerWidth) {
        menu.style.left = `${x - rect.width}px`
      }
      if (rect.bottom > window.innerHeight) {
        menu.style.top = `${y - rect.height}px`
      }
    }
  }, [x, y])

  const handleDownload = async () => {
    if (type !== 'file') return
    try {
      const response = await filesAPI.download(item.id)
      window.open(response.data.downloadUrl, '_blank')
      toast.success('Download started')
    } catch (error) {
      toast.error('Download failed')
    }
    onClose()
  }

  const handleStar = async () => {
    try {
      const api = type === 'file' ? filesAPI : foldersAPI
      if (item.starred) {
        await api.unstar(item.id)
        toast.success('Removed from starred')
      } else {
        await api.star(item.id)
        toast.success('Added to starred')
      }
      onRefresh()
    } catch (error) {
      toast.error('Failed to update')
    }
    onClose()
  }

  const handleDelete = async () => {
    try {
      const api = type === 'file' ? filesAPI : foldersAPI
      await api.delete(item.id)
      toast.success('Moved to trash')
      onRefresh()
    } catch (error) {
      toast.error('Failed to delete')
    }
    onClose()
  }

  const handleRename = async () => {
    if (!newName.trim() || newName === item.name) {
      setShowRename(false)
      return
    }
    try {
      const api = type === 'file' ? filesAPI : foldersAPI
      await api.rename(item.id, newName.trim())
      toast.success('Renamed successfully')
      onRefresh()
    } catch (error) {
      toast.error('Failed to rename')
    }
    setShowRename(false)
    onClose()
  }

  const handleShare = async () => {
    if (!shareEmail.trim()) return
    try {
      await sharesAPI.share({
        [type === 'file' ? 'fileId' : 'folderId']: item.id,
        email: shareEmail.trim(),
        permission: sharePermission
      })
      toast.success(`Shared with ${shareEmail}`)
      setShowShare(false)
    } catch (error) {
      toast.error('Failed to share')
    }
    onClose()
  }

  const handleCopyLink = async () => {
    try {
      const response = await sharesAPI.createLink({
        [type === 'file' ? 'fileId' : 'folderId']: item.id,
        expiresIn: 7 // 7 days
      })
      await navigator.clipboard.writeText(response.data.url)
      toast.success('Link copied to clipboard')
    } catch (error) {
      toast.error('Failed to create link')
    }
    onClose()
  }

  if (showRename) {
    return (
      <div
        ref={menuRef}
        className="fixed bg-white rounded-xl shadow-xl border border-gray-200 p-4 z-50 w-72"
        style={{ left: x, top: y }}
        onClick={e => e.stopPropagation()}
      >
        <h3 className="text-sm font-medium text-gray-900 mb-3">Rename</h3>
        <input
          type="text"
          value={newName}
          onChange={e => setNewName(e.target.value)}
          className="w-full px-3 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-blue-500 focus:border-transparent text-sm"
          autoFocus
          onKeyDown={e => {
            if (e.key === 'Enter') handleRename()
            if (e.key === 'Escape') onClose()
          }}
        />
        <div className="flex gap-2 mt-3">
          <button
            onClick={onClose}
            className="flex-1 px-3 py-1.5 text-sm border border-gray-300 rounded-lg hover:bg-gray-50"
          >
            Cancel
          </button>
          <button
            onClick={handleRename}
            className="flex-1 px-3 py-1.5 text-sm bg-blue-600 text-white rounded-lg hover:bg-blue-700"
          >
            Save
          </button>
        </div>
      </div>
    )
  }

  if (showShare) {
    return (
      <div
        ref={menuRef}
        className="fixed bg-white rounded-xl shadow-xl border border-gray-200 p-4 z-50 w-80"
        style={{ left: x, top: y }}
        onClick={e => e.stopPropagation()}
      >
        <h3 className="text-sm font-medium text-gray-900 mb-3">Share "{item.name}"</h3>
        <input
          type="email"
          value={shareEmail}
          onChange={e => setShareEmail(e.target.value)}
          placeholder="Email address"
          className="w-full px-3 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-blue-500 focus:border-transparent text-sm"
          autoFocus
        />
        <select
          value={sharePermission}
          onChange={e => setSharePermission(e.target.value)}
          className="w-full mt-2 px-3 py-2 border border-gray-300 rounded-lg text-sm"
        >
          <option value="READ">Can view</option>
          <option value="WRITE">Can edit</option>
        </select>
        <div className="flex gap-2 mt-3">
          <button
            onClick={onClose}
            className="flex-1 px-3 py-1.5 text-sm border border-gray-300 rounded-lg hover:bg-gray-50"
          >
            Cancel
          </button>
          <button
            onClick={handleShare}
            className="flex-1 px-3 py-1.5 text-sm bg-blue-600 text-white rounded-lg hover:bg-blue-700"
          >
            Share
          </button>
        </div>
      </div>
    )
  }

  return (
    <div
      ref={menuRef}
      className="fixed bg-white rounded-xl shadow-xl border border-gray-200 py-2 z-50 w-48"
      style={{ left: x, top: y }}
      onClick={e => e.stopPropagation()}
    >
      {type === 'file' && (
        <button
          onClick={handleDownload}
          className="w-full flex items-center gap-3 px-4 py-2 text-sm text-gray-700 hover:bg-gray-100"
        >
          <Download className="w-4 h-4" />
          Download
        </button>
      )}
      
      <button
        onClick={handleStar}
        className="w-full flex items-center gap-3 px-4 py-2 text-sm text-gray-700 hover:bg-gray-100"
      >
        <Star className={`w-4 h-4 ${item.starred ? 'fill-yellow-400 text-yellow-400' : ''}`} />
        {item.starred ? 'Remove star' : 'Add star'}
      </button>

      <button
        onClick={() => setShowShare(true)}
        className="w-full flex items-center gap-3 px-4 py-2 text-sm text-gray-700 hover:bg-gray-100"
      >
        <Share2 className="w-4 h-4" />
        Share
      </button>

      <button
        onClick={handleCopyLink}
        className="w-full flex items-center gap-3 px-4 py-2 text-sm text-gray-700 hover:bg-gray-100"
      >
        <Link className="w-4 h-4" />
        Copy link
      </button>

      <div className="my-1 border-t border-gray-200" />

      <button
        onClick={() => setShowRename(true)}
        className="w-full flex items-center gap-3 px-4 py-2 text-sm text-gray-700 hover:bg-gray-100"
      >
        <Pencil className="w-4 h-4" />
        Rename
      </button>

      <div className="my-1 border-t border-gray-200" />

      <button
        onClick={handleDelete}
        className="w-full flex items-center gap-3 px-4 py-2 text-sm text-red-600 hover:bg-red-50"
      >
        <Trash2 className="w-4 h-4" />
        Delete
      </button>
    </div>
  )
}

export default ContextMenu
