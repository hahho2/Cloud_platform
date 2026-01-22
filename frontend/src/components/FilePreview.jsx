import { useState } from 'react'
import { X, Download, Share2, Trash2, Star, ExternalLink } from 'lucide-react'
import { filesAPI } from '../services/api'
import { formatFileSize, getFileIcon } from '../utils/fileUtils'
import { format } from 'date-fns'
import toast from 'react-hot-toast'

const FilePreview = ({ file, onClose }) => {
  const [loading, setLoading] = useState(false)
  const Icon = getFileIcon(file.mimeType || file.contentType)

  const isImage = file.mimeType?.startsWith('image/') || file.contentType?.startsWith('image/')
  const isVideo = file.mimeType?.startsWith('video/') || file.contentType?.startsWith('video/')
  const isAudio = file.mimeType?.startsWith('audio/') || file.contentType?.startsWith('audio/')
  const isPDF = file.mimeType === 'application/pdf' || file.contentType === 'application/pdf'

  const handleDownload = async () => {
    setLoading(true)
    try {
      const response = await filesAPI.download(file.id)
      const { downloadUrl } = response.data
      
      // Open download URL
      window.open(downloadUrl, '_blank')
      toast.success('Download started')
    } catch (error) {
      toast.error('Failed to download file')
    } finally {
      setLoading(false)
    }
  }

  const handleStar = async () => {
    try {
      if (file.starred) {
        await filesAPI.unstar(file.id)
        toast.success('Removed from starred')
      } else {
        await filesAPI.star(file.id)
        toast.success('Added to starred')
      }
    } catch (error) {
      toast.error('Failed to update')
    }
  }

  const renderPreview = () => {
    if (isImage && file.previewUrl) {
      return (
        <img 
          src={file.previewUrl}
          alt={file.name}
          className="max-w-full max-h-full object-contain"
        />
      )
    }

    if (isVideo && file.previewUrl) {
      return (
        <video 
          src={file.previewUrl}
          controls
          className="max-w-full max-h-full"
        />
      )
    }

    if (isAudio && file.previewUrl) {
      return (
        <div className="flex flex-col items-center gap-4">
          <Icon className="w-24 h-24 text-purple-500" />
          <audio src={file.previewUrl} controls className="w-full max-w-md" />
        </div>
      )
    }

    if (isPDF && file.previewUrl) {
      return (
        <iframe
          src={file.previewUrl}
          className="w-full h-full"
          title={file.name}
        />
      )
    }

    // Default: Show icon
    return (
      <div className="flex flex-col items-center">
        <Icon className="w-32 h-32 text-gray-400" />
        <p className="text-gray-500 mt-4">Preview not available</p>
      </div>
    )
  }

  return (
    <div className="fixed inset-0 bg-black/90 flex flex-col z-50">
      {/* Header */}
      <div className="flex items-center justify-between px-6 py-4 bg-black/50">
        <div className="flex items-center gap-4 min-w-0">
          <Icon className="w-8 h-8 text-white flex-shrink-0" />
          <div className="min-w-0">
            <h2 className="text-white font-medium truncate">{file.name}</h2>
            <p className="text-gray-400 text-sm">
              {formatFileSize(file.size)} • {file.updatedAt && format(new Date(file.updatedAt), 'MMM d, yyyy')}
            </p>
          </div>
        </div>

        <div className="flex items-center gap-2">
          <button
            onClick={handleStar}
            className={`p-2 rounded-lg hover:bg-white/10 transition ${file.starred ? 'text-yellow-400' : 'text-white'}`}
            title={file.starred ? 'Remove from starred' : 'Add to starred'}
          >
            <Star className={`w-5 h-5 ${file.starred ? 'fill-yellow-400' : ''}`} />
          </button>
          <button
            onClick={handleDownload}
            disabled={loading}
            className="p-2 text-white rounded-lg hover:bg-white/10 transition"
            title="Download"
          >
            <Download className="w-5 h-5" />
          </button>
          <button
            onClick={onClose}
            className="p-2 text-white rounded-lg hover:bg-white/10 transition"
          >
            <X className="w-6 h-6" />
          </button>
        </div>
      </div>

      {/* Preview Area */}
      <div className="flex-1 flex items-center justify-center p-8 overflow-hidden">
        {renderPreview()}
      </div>
    </div>
  )
}

export default FilePreview
