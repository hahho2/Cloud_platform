import { Folder, Star, Trash2, MoreVertical } from 'lucide-react'
import { format } from 'date-fns'

const FolderCard = ({ 
  folder, 
  viewMode = 'grid', 
  onClick, 
  onContextMenu,
  onStar,
  onDelete,
  sharedBy
}) => {
  if (viewMode === 'list') {
    return (
      <div 
        className="flex items-center p-3 bg-white rounded-xl border border-gray-200 hover:border-yellow-300 hover:shadow-sm cursor-pointer transition group"
        onClick={onClick}
        onContextMenu={onContextMenu}
      >
        <div className="w-10 h-10 bg-yellow-50 rounded-lg flex items-center justify-center mr-4">
          <Folder className="w-5 h-5 text-yellow-600 fill-yellow-500" />
        </div>
        
        <div className="flex-1 min-w-0">
          <p className="text-sm font-medium text-gray-900 truncate">{folder.name}</p>
          <p className="text-xs text-gray-500">
            {folder.updatedAt && format(new Date(folder.updatedAt), 'MMM d, yyyy')}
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
            className={`p-2 rounded-lg hover:bg-gray-100 ${folder.starred ? 'text-yellow-500' : 'text-gray-400'}`}
          >
            <Star className={`w-4 h-4 ${folder.starred ? 'fill-yellow-500' : ''}`} />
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
      className="bg-white rounded-xl border border-gray-200 overflow-hidden hover:border-yellow-300 hover:shadow-md cursor-pointer transition group"
      onClick={onClick}
      onContextMenu={onContextMenu}
    >
      {/* Icon */}
      <div className="h-32 bg-gradient-to-br from-yellow-50 to-amber-100 flex items-center justify-center relative">
        <Folder className="w-16 h-16 text-yellow-500 fill-yellow-400" />
        
        {/* Star Badge */}
        {folder.starred && (
          <div className="absolute top-2 left-2">
            <Star className="w-4 h-4 text-yellow-500 fill-yellow-500" />
          </div>
        )}

        {/* Hover Actions */}
        <div className="absolute top-2 right-2 opacity-0 group-hover:opacity-100 transition">
          <button
            onClick={(e) => { e.stopPropagation(); onStar?.(); }}
            className={`p-1.5 bg-white rounded-lg shadow-md hover:bg-gray-50 ${folder.starred ? 'text-yellow-500' : 'text-gray-500'}`}
          >
            <Star className={`w-4 h-4 ${folder.starred ? 'fill-yellow-500' : ''}`} />
          </button>
        </div>
      </div>

      {/* Info */}
      <div className="p-3">
        <p className="text-sm font-medium text-gray-900 truncate" title={folder.name}>
          {folder.name}
        </p>
        <p className="text-xs text-gray-500 mt-1">
          Folder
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

export default FolderCard
