import { useState, useEffect } from 'react'
import { useParams, useNavigate } from 'react-router-dom'
import { filesAPI, foldersAPI } from '../services/api'
import Layout from '../components/Layout'
import FileCard from '../components/FileCard'
import FolderCard from '../components/FolderCard'
import UploadArea from '../components/UploadArea'
import CreateFolderModal from '../components/CreateFolderModal'
import FilePreview from '../components/FilePreview'
import ContextMenu from '../components/ContextMenu'
import Breadcrumb from '../components/Breadcrumb'
import { 
  Grid, 
  List, 
  Plus, 
  FolderPlus, 
  Upload,
  Loader2,
  FileX 
} from 'lucide-react'
import toast from 'react-hot-toast'

const Dashboard = () => {
  const { folderId } = useParams()
  const navigate = useNavigate()
  
  const [files, setFiles] = useState([])
  const [folders, setFolders] = useState([])
  const [currentFolder, setCurrentFolder] = useState(null)
  const [loading, setLoading] = useState(true)
  const [viewMode, setViewMode] = useState('grid')
  const [showCreateFolder, setShowCreateFolder] = useState(false)
  const [showUploadArea, setShowUploadArea] = useState(false)
  const [selectedItem, setSelectedItem] = useState(null)
  const [previewFile, setPreviewFile] = useState(null)
  const [contextMenu, setContextMenu] = useState(null)
  const [breadcrumbs, setBreadcrumbs] = useState([])

  useEffect(() => {
    loadContent()
  }, [folderId])

  const loadContent = async () => {
    setLoading(true)
    try {
      const [filesRes, foldersRes] = await Promise.all([
        filesAPI.getAll(folderId || null),
        foldersAPI.getAll(folderId || null)
      ])
      
      setFiles(filesRes.data)
      setFolders(foldersRes.data)
      
      if (folderId) {
        const folderRes = await foldersAPI.getById(folderId)
        setCurrentFolder(folderRes.data)
        buildBreadcrumbs(folderRes.data)
      } else {
        setCurrentFolder(null)
        setBreadcrumbs([])
      }
    } catch (error) {
      toast.error('Failed to load content')
    } finally {
      setLoading(false)
    }
  }

  const buildBreadcrumbs = (folder) => {
    const crumbs = []
    let current = folder
    while (current) {
      crumbs.unshift({ id: current.id, name: current.name })
      current = current.parent
    }
    setBreadcrumbs(crumbs)
  }

  const handleCreateFolder = async (name) => {
    try {
      await foldersAPI.create(name, folderId || null)
      toast.success('Folder created')
      setShowCreateFolder(false)
      loadContent()
    } catch (error) {
      toast.error('Failed to create folder')
    }
  }

  const handleDeleteFile = async (file) => {
    try {
      await filesAPI.delete(file.id)
      toast.success('File moved to trash')
      loadContent()
    } catch (error) {
      toast.error('Failed to delete file')
    }
  }

  const handleDeleteFolder = async (folder) => {
    try {
      await foldersAPI.delete(folder.id)
      toast.success('Folder moved to trash')
      loadContent()
    } catch (error) {
      toast.error('Failed to delete folder')
    }
  }

  const handleStarFile = async (file) => {
    try {
      if (file.starred) {
        await filesAPI.unstar(file.id)
        toast.success('Removed from starred')
      } else {
        await filesAPI.star(file.id)
        toast.success('Added to starred')
      }
      loadContent()
    } catch (error) {
      toast.error('Failed to update star')
    }
  }

  const handleStarFolder = async (folder) => {
    try {
      if (folder.starred) {
        await foldersAPI.unstar(folder.id)
        toast.success('Removed from starred')
      } else {
        await foldersAPI.star(folder.id)
        toast.success('Added to starred')
      }
      loadContent()
    } catch (error) {
      toast.error('Failed to update star')
    }
  }

  const handleUploadComplete = () => {
    loadContent()
    setShowUploadArea(false)
  }

  const handleContextMenu = (e, item, type) => {
    e.preventDefault()
    setContextMenu({
      x: e.clientX,
      y: e.clientY,
      item,
      type
    })
  }

  const closeContextMenu = () => {
    setContextMenu(null)
  }

  return (
    <Layout>
      <div className="p-6" onClick={closeContextMenu}>
        {/* Header */}
        <div className="flex items-center justify-between mb-6">
          <div>
            <h1 className="text-2xl font-bold text-gray-900">
              {currentFolder ? currentFolder.name : 'My Drive'}
            </h1>
            <Breadcrumb items={breadcrumbs} />
          </div>
          
          <div className="flex items-center gap-3">
            {/* View Toggle */}
            <div className="flex items-center bg-gray-100 rounded-lg p-1">
              <button
                onClick={() => setViewMode('grid')}
                className={`p-2 rounded-md transition ${viewMode === 'grid' ? 'bg-white shadow-sm' : 'hover:bg-gray-200'}`}
              >
                <Grid className="w-4 h-4" />
              </button>
              <button
                onClick={() => setViewMode('list')}
                className={`p-2 rounded-md transition ${viewMode === 'list' ? 'bg-white shadow-sm' : 'hover:bg-gray-200'}`}
              >
                <List className="w-4 h-4" />
              </button>
            </div>

            {/* Actions */}
            <button
              onClick={() => setShowUploadArea(true)}
              className="flex items-center gap-2 px-4 py-2 bg-blue-600 text-white rounded-lg hover:bg-blue-700 transition"
            >
              <Upload className="w-4 h-4" />
              Upload
            </button>
            <button
              onClick={() => setShowCreateFolder(true)}
              className="flex items-center gap-2 px-4 py-2 border border-gray-300 rounded-lg hover:bg-gray-50 transition"
            >
              <FolderPlus className="w-4 h-4" />
              New Folder
            </button>
          </div>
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
                <FileX className="w-16 h-16 mb-4 text-gray-300" />
                <p className="text-lg font-medium">No files or folders</p>
                <p className="text-sm">Upload files or create a folder to get started</p>
              </div>
            ) : (
              <>
                {/* Folders */}
                {folders.length > 0 && (
                  <div className="mb-6">
                    <h2 className="text-sm font-medium text-gray-500 mb-3">Folders</h2>
                    <div className={viewMode === 'grid' 
                      ? 'grid grid-cols-2 md:grid-cols-4 lg:grid-cols-6 gap-4'
                      : 'space-y-2'
                    }>
                      {folders.map((folder) => (
                        <FolderCard
                          key={folder.id}
                          folder={folder}
                          viewMode={viewMode}
                          onClick={() => navigate(`/folder/${folder.id}`)}
                          onContextMenu={(e) => handleContextMenu(e, folder, 'folder')}
                          onStar={() => handleStarFolder(folder)}
                          onDelete={() => handleDeleteFolder(folder)}
                        />
                      ))}
                    </div>
                  </div>
                )}

                {/* Files */}
                {files.length > 0 && (
                  <div>
                    <h2 className="text-sm font-medium text-gray-500 mb-3">Files</h2>
                    <div className={viewMode === 'grid' 
                      ? 'grid grid-cols-2 md:grid-cols-4 lg:grid-cols-6 gap-4'
                      : 'space-y-2'
                    }>
                      {files.map((file) => (
                        <FileCard
                          key={file.id}
                          file={file}
                          viewMode={viewMode}
                          onClick={() => setPreviewFile(file)}
                          onContextMenu={(e) => handleContextMenu(e, file, 'file')}
                          onStar={() => handleStarFile(file)}
                          onDelete={() => handleDeleteFile(file)}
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

      {/* Modals */}
      {showUploadArea && (
        <UploadArea
          folderId={folderId}
          onClose={() => setShowUploadArea(false)}
          onComplete={handleUploadComplete}
        />
      )}

      {showCreateFolder && (
        <CreateFolderModal
          onClose={() => setShowCreateFolder(false)}
          onCreate={handleCreateFolder}
        />
      )}

      {previewFile && (
        <FilePreview
          file={previewFile}
          onClose={() => setPreviewFile(null)}
        />
      )}

      {contextMenu && (
        <ContextMenu
          x={contextMenu.x}
          y={contextMenu.y}
          item={contextMenu.item}
          type={contextMenu.type}
          onClose={closeContextMenu}
          onRefresh={loadContent}
        />
      )}
    </Layout>
  )
}

export default Dashboard
