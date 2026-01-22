import { 
  File, 
  FileImage, 
  FileVideo, 
  FileAudio, 
  FileText, 
  FileCode,
  FileArchive,
  FileSpreadsheet,
  Star,
  MoreVertical,
  Download,
  Trash2,
  Share2
} from 'lucide-react'
import { format } from 'date-fns'
import { formatFileSize, getFileIcon } from '../utils/fileUtils'

const FileCard = ({ 
  file, 
  viewMode = 'grid', 
  onClick, 
  onContextMenu,
  onStar,
  onDelete,
  sharedBy
}) => {
  const Icon = getFileIcon(file.mimeType || file.contentType)

  if (viewMode === 'list') {
    return (
      <div 
        className="flex items-center p-3 bg-white rounded-xl border border-gray-200 hover:border-blue-300 hover:shadow-sm cursor-pointer transition group"
        onClick={onClick}
        onContextMenu={onContextMenu}
      >
        <div className="w-10 h-10 bg-blue-50 rounded-lg flex items-center justify-center mr-4">
          <Icon className="w-5 h-5 text-blue-600" />
        </div>
        
        <div className="flex-1 min-w-0">
          <p className="text-sm font-medium text-gray-900 truncate">{file.name}</p>
          <p className="text-xs text-gray-500">
            {formatFileSize(file.size)} • {file.updatedAt && format(new Date(file.updatedAt), 'MMM d, yyyy')}
          </p>
        </div>

        {sharedBy && (
          <div className="mr-4 text-xs text-gray-500">
            Shared by {sharedBy.fullName || sharedBy.email}
          </div>
        )}

        <div className="flex items-center gap-1 opacity-0 group-hover:opacity-100 transition">
          <button
            onClick={(e) => { e.stopPropagation(); onStar?.(); }}
            className={`p-2 rounded-lg hover:bg-gray-100 ${file.starred ? 'text-yellow-500' : 'text-gray-400'}`}
          >
            <Star className={`w-4 h-4 ${file.starred ? 'fill-yellow-500' : ''}`} />
          </button>
          <button
            onClick={(e) => { e.stopPropagation(); onDelete?.(); }}
            className="p-2 rounded-lg hover:bg-red-50 text-gray-400 hover:text-red-500"
          >
            <Trash2 className="w-4 h-4" />
          </button>
        </div>
      </div>
    )
  }

  // Grid View
  return (
    <div 
      className="bg-white rounded-xl border border-gray-200 overflow-hidden hover:border-blue-300 hover:shadow-md cursor-pointer transition group"
      onClick={onClick}
      onContextMenu={onContextMenu}
    >
      {/* Thumbnail */}
      <div className="h-32 bg-gradient-to-br from-gray-50 to-gray-100 flex items-center justify-center relative">
        {file.thumbnailUrl ? (
          <img 
            src={file.thumbnailUrl} 
            alt={file.name}
            className="w-full h-full object-cover"
          />
        ) : (
          <Icon className="w-12 h-12 text-blue-500" />
        )}
        
        {/* Star Badge */}
        {file.starred && (
          <div className="absolute top-2 left-2">
            <Star className="w-4 h-4 text-yellow-500 fill-yellow-500" />
          </div>
        )}

        {/* Hover Actions */}
        <div className="absolute top-2 right-2 opacity-0 group-hover:opacity-100 transition">
          <button
            onClick={(e) => { e.stopPropagation(); onStar?.(); }}
            className={`p-1.5 bg-white rounded-lg shadow-md hover:bg-gray-50 ${file.starred ? 'text-yellow-500' : 'text-gray-500'}`}
          >
            <Star className={`w-4 h-4 ${file.starred ? 'fill-yellow-500' : ''}`} />
          </button>
        </div>
      </div>

      {/* Info */}
      <div className="p-3">
        <p className="text-sm font-medium text-gray-900 truncate" title={file.name}>
          {file.name}
        </p>
        <p className="text-xs text-gray-500 mt-1">
          {formatFileSize(file.size)}
        </p>
        {sharedBy && (
          <p className="text-xs text-blue-600 mt-1 truncate">
            From {sharedBy.fullName || sharedBy.email}
          </p>
        )}
      </div>
    </div>
  )
}

export default FileCard
