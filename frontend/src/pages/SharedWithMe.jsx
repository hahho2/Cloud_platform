import { useState, useEffect } from 'react'
import { sharesAPI } from '../services/api'
import Layout from '../components/Layout'
import FileCard from '../components/FileCard'
import FolderCard from '../components/FolderCard'
import { Loader2, Users, FileX } from 'lucide-react'
import toast from 'react-hot-toast'

const SharedWithMe = () => {
  const [sharedItems, setSharedItems] = useState([])
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    loadSharedItems()
  }, [])

  const loadSharedItems = async () => {
    try {
      const response = await sharesAPI.getSharedWithMe()
      setSharedItems(response.data)
    } catch (error) {
      toast.error('Failed to load shared items')
    } finally {
      setLoading(false)
    }
  }

  const files = sharedItems.filter(item => item.file)
  const folders = sharedItems.filter(item => item.folder)

  return (
    <Layout>
      <div className="p-6">
        {/* Header */}
        <div className="flex items-center gap-3 mb-6">
          <Users className="w-8 h-8 text-blue-600" />
          <h1 className="text-2xl font-bold text-gray-900">Shared with me</h1>
        </div>

        {/* Loading State */}
        {loading ? (
          <div className="flex items-center justify-center h-64">
            <Loader2 className="w-8 h-8 animate-spin text-blue-600" />
          </div>
        ) : (
          <>
            {/* Empty State */}
            {sharedItems.length === 0 ? (
              <div className="flex flex-col items-center justify-center h-64 text-gray-500">
                <Users className="w-16 h-16 mb-4 text-gray-300" />
                <p className="text-lg font-medium">Nothing shared with you</p>
                <p className="text-sm">Files and folders shared with you will appear here</p>
              </div>
            ) : (
              <>
                {/* Folders */}
                {folders.length > 0 && (
                  <div className="mb-6">
                    <h2 className="text-sm font-medium text-gray-500 mb-3">Folders</h2>
                    <div className="grid grid-cols-2 md:grid-cols-4 lg:grid-cols-6 gap-4">
                      {folders.map((share) => (
                        <FolderCard
                          key={share.id}
                          folder={share.folder}
                          viewMode="grid"
                          sharedBy={share.sharedBy}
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
                      {files.map((share) => (
                        <FileCard
                          key={share.id}
                          file={share.file}
                          viewMode="grid"
                          sharedBy={share.sharedBy}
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

export default SharedWithMe
