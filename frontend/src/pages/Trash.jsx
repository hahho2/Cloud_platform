import { useState, useEffect } from 'react'
import { trashAPI } from '../services/api'
import Layout from '../components/Layout'
import { 
  Loader2, 
  Trash2, 
  RotateCcw, 
  Trash, 
  File, 
  Folder,
  AlertTriangle 
} from 'lucide-react'
import toast from 'react-hot-toast'
import { format } from 'date-fns'

const TrashPage = () => {
  const [items, setItems] = useState([])
  const [loading, setLoading] = useState(true)
  const [showEmptyConfirm, setShowEmptyConfirm] = useState(false)

  useEffect(() => {
    loadTrash()
  }, [])

  const loadTrash = async () => {
    try {
      const response = await trashAPI.getAll()
      setItems(response.data)
    } catch (error) {
      toast.error('Failed to load trash')
    } finally {
      setLoading(false)
    }
  }

  const handleRestore = async (item) => {
    try {
      const type = item.file ? 'file' : 'folder'
      const id = item.file?.id || item.folder?.id
      await trashAPI.restore(id, type)
      toast.success('Item restored')
      loadTrash()
    } catch (error) {
      toast.error('Failed to restore item')
    }
  }

  const handleDelete = async (item) => {
    try {
      const type = item.file ? 'file' : 'folder'
      const id = item.file?.id || item.folder?.id
      await trashAPI.permanentDelete(id, type)
      toast.success('Item permanently deleted')
      loadTrash()
    } catch (error) {
      toast.error('Failed to delete item')
    }
  }

  const handleEmptyTrash = async () => {
    try {
      await trashAPI.emptyTrash()
      toast.success('Trash emptied')
      setShowEmptyConfirm(false)
      loadTrash()
    } catch (error) {
      toast.error('Failed to empty trash')
    }
  }

  return (
    <Layout>
      <div className="p-6">
        {/* Header */}
        <div className="flex items-center justify-between mb-6">
          <div className="flex items-center gap-3">
            <Trash2 className="w-8 h-8 text-gray-500" />
            <h1 className="text-2xl font-bold text-gray-900">Trash</h1>
          </div>
          
          {items.length > 0 && (
            <button
              onClick={() => setShowEmptyConfirm(true)}
              className="flex items-center gap-2 px-4 py-2 text-red-600 border border-red-200 rounded-lg hover:bg-red-50 transition"
            >
              <Trash className="w-4 h-4" />
              Empty Trash
            </button>
          )}
        </div>

        {/* Info Banner */}
        <div className="bg-amber-50 border border-amber-200 rounded-lg p-4 mb-6">
          <p className="text-sm text-amber-800">
            Items in trash will be automatically deleted after 30 days
          </p>
        </div>

        {/* Loading State */}
        {loading ? (
          <div className="flex items-center justify-center h-64">
            <Loader2 className="w-8 h-8 animate-spin text-blue-600" />
          </div>
        ) : (
          <>
            {/* Empty State */}
            {items.length === 0 ? (
              <div className="flex flex-col items-center justify-center h-64 text-gray-500">
                <Trash2 className="w-16 h-16 mb-4 text-gray-300" />
                <p className="text-lg font-medium">Trash is empty</p>
                <p className="text-sm">Deleted items will appear here</p>
              </div>
            ) : (
              <div className="bg-white rounded-xl border border-gray-200 overflow-hidden">
                <table className="w-full">
                  <thead className="bg-gray-50 border-b border-gray-200">
                    <tr>
                      <th className="text-left px-6 py-3 text-sm font-medium text-gray-500">Name</th>
                      <th className="text-left px-6 py-3 text-sm font-medium text-gray-500">Type</th>
                      <th className="text-left px-6 py-3 text-sm font-medium text-gray-500">Deleted</th>
                      <th className="text-right px-6 py-3 text-sm font-medium text-gray-500">Actions</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-gray-200">
                    {items.map((item, index) => {
                      const isFile = !!item.file
                      const data = item.file || item.folder
                      return (
                        <tr key={index} className="hover:bg-gray-50">
                          <td className="px-6 py-4">
                            <div className="flex items-center gap-3">
                              {isFile ? (
                                <File className="w-5 h-5 text-blue-500" />
                              ) : (
                                <Folder className="w-5 h-5 text-yellow-500 fill-yellow-500" />
                              )}
                              <span className="text-gray-900">{data.name}</span>
                            </div>
                          </td>
                          <td className="px-6 py-4 text-gray-500">
                            {isFile ? 'File' : 'Folder'}
                          </td>
                          <td className="px-6 py-4 text-gray-500">
                            {data.deletedAt && format(new Date(data.deletedAt), 'MMM d, yyyy')}
                          </td>
                          <td className="px-6 py-4">
                            <div className="flex items-center justify-end gap-2">
                              <button
                                onClick={() => handleRestore(item)}
                                className="p-2 text-gray-500 hover:text-blue-600 hover:bg-blue-50 rounded-lg transition"
                                title="Restore"
                              >
                                <RotateCcw className="w-4 h-4" />
                              </button>
                              <button
                                onClick={() => handleDelete(item)}
                                className="p-2 text-gray-500 hover:text-red-600 hover:bg-red-50 rounded-lg transition"
                                title="Delete permanently"
                              >
                                <Trash className="w-4 h-4" />
                              </button>
                            </div>
                          </td>
                        </tr>
                      )
                    })}
                  </tbody>
                </table>
              </div>
            )}
          </>
        )}
      </div>

      {/* Empty Trash Confirmation Modal */}
      {showEmptyConfirm && (
        <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-50">
          <div className="bg-white rounded-2xl p-6 max-w-md w-full mx-4">
            <div className="flex items-center gap-3 mb-4">
              <div className="w-12 h-12 bg-red-100 rounded-full flex items-center justify-center">
                <AlertTriangle className="w-6 h-6 text-red-600" />
              </div>
              <div>
                <h2 className="text-lg font-semibold text-gray-900">Empty Trash?</h2>
                <p className="text-sm text-gray-500">This action cannot be undone</p>
              </div>
            </div>
            
            <p className="text-gray-600 mb-6">
              All items in trash will be permanently deleted. You won't be able to recover them.
            </p>

            <div className="flex gap-3">
              <button
                onClick={() => setShowEmptyConfirm(false)}
                className="flex-1 px-4 py-2 border border-gray-300 rounded-lg hover:bg-gray-50 transition"
              >
                Cancel
              </button>
              <button
                onClick={handleEmptyTrash}
                className="flex-1 px-4 py-2 bg-red-600 text-white rounded-lg hover:bg-red-700 transition"
              >
                Empty Trash
              </button>
            </div>
          </div>
        </div>
      )}
    </Layout>
  )
}

export default TrashPage
