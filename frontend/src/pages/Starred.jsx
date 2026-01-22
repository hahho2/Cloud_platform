import { useState, useEffect } from 'react'
import { filesAPI, foldersAPI } from '../services/api'
import Layout from '../components/Layout'
import FileCard from '../components/FileCard'
import FolderCard from '../components/FolderCard'
import { Loader2, Star, FileX } from 'lucide-react'
import toast from 'react-hot-toast'

const Starred = () => {
  const [files, setFiles] = useState([])
  const [folders, setFolders] = useState([])
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    loadStarred()
  }, [])

  const loadStarred = async () => {
    try {
      // Fetch all files and folders, then filter starred ones
      const [filesRes, foldersRes] = await Promise.all([
        filesAPI.getAll(),
        foldersAPI.getAll()
      ])
      
      setFiles(filesRes.data.filter(f => f.starred))
      setFolders(foldersRes.data.filter(f => f.starred))
    } catch (error) {
      toast.error('Failed to load starred items')
    } finally {
      setLoading(false)
    }
  }

  const handleUnstarFile = async (file) => {
    try {
      await filesAPI.unstar(file.id)
      toast.success('Removed from starred')
      loadStarred()
    } catch (error) {
      toast.error('Failed to update')
    }
  }

  const handleUnstarFolder = async (folder) => {
    try {
      await foldersAPI.unstar(folder.id)
      toast.success('Removed from starred')
      loadStarred()
    } catch (error) {
      toast.error('Failed to update')
    }
  }

  return (
    <Layout>
      <div className="p-6">
        {/* Header */}
        <div className="flex items-center gap-3 mb-6">
          <Star className="w-8 h-8 text-yellow-500 fill-yellow-500" />
          <h1 className="text-2xl font-bold text-gray-900">Starred</h1>
        </div>

        {/* Loading State */}
        {loading ? (
          <div className="flex items-center justify-center h-64">
            <Loader2 className="w-8 h-8 animate-spin text-blue-600" />
          </div>
        ) : (
          <>
            {/* Empty State */}
            {files.length === 0 && folders.length === 0 ? (
              <div className="flex flex-col items-center justify-center h-64 text-gray-500">
                <Star className="w-16 h-16 mb-4 text-gray-300" />
                <p className="text-lg font-medium">No starred items</p>
                <p className="text-sm">Star files and folders for quick access</p>
              </div>
            ) : (
              <>
                {/* Folders */}
                {folders.length > 0 && (
                  <div className="mb-6">
                    <h2 className="text-sm font-medium text-gray-500 mb-3">Folders</h2>
                    <div className="grid grid-cols-2 md:grid-cols-4 lg:grid-cols-6 gap-4">
                      {folders.map((folder) => (
                        <FolderCard
                          key={folder.id}
                          folder={folder}
                          viewMode="grid"
                          onStar={() => handleUnstarFolder(folder)}
                        />
                      ))}
                    </div>
                  </div>
                )}

                {/* Files */}
                {files.length > 0 && (
                  <div>
                    <h2 className="text-sm font-medium text-gray-500 mb-3">Files</h2>
                    <div className="grid grid-cols-2 md:grid-cols-4 lg:grid-cols-6 gap-4">
                      {files.map((file) => (
                        <FileCard
                          key={file.id}
                          file={file}
                          viewMode="grid"
                          onStar={() => handleUnstarFile(file)}
                        />
                      ))}
                    </div>
                  </div>
                )}
              </>
            )}
          </>
        )}
      </div>
    </Layout>
  )
}

export default Starred
