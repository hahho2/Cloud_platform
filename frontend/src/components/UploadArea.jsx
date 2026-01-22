import { useCallback, useState } from 'react'
import { useDropzone } from 'react-dropzone'
import { filesAPI } from '../services/api'
import { X, Upload, File, CheckCircle, AlertCircle, Loader2 } from 'lucide-react'
import { formatFileSize } from '../utils/fileUtils'
import toast from 'react-hot-toast'

const UploadArea = ({ folderId, onClose, onComplete }) => {
  const [uploads, setUploads] = useState([])

  const onDrop = useCallback(async (acceptedFiles) => {
    const newUploads = acceptedFiles.map(file => ({
      file,
      id: Math.random().toString(36).substr(2, 9),
      status: 'pending',
      progress: 0
    }))

    setUploads(prev => [...prev, ...newUploads])

    for (const upload of newUploads) {
      await uploadFile(upload)
    }
  }, [folderId])

  const uploadFile = async (upload) => {
    setUploads(prev => prev.map(u => 
      u.id === upload.id ? { ...u, status: 'uploading', progress: 10 } : u
    ))

    try {
      // Step 1: Initiate upload
      const initiateRes = await filesAPI.initiateUpload({
        name: upload.file.name,
        contentType: upload.file.type,
        size: upload.file.size,
        folderId: folderId || null
      })

      setUploads(prev => prev.map(u => 
        u.id === upload.id ? { ...u, progress: 30 } : u
      ))

      const { id: fileId, uploadUrl } = initiateRes.data

      // Step 2: Upload to presigned URL
      if (uploadUrl) {
        await fetch(uploadUrl, {
          method: 'PUT',
          body: upload.file,
          headers: {
            'Content-Type': upload.file.type
          }
        })
      }

      setUploads(prev => prev.map(u => 
        u.id === upload.id ? { ...u, progress: 80 } : u
      ))

      // Step 3: Complete upload
      await filesAPI.completeUpload(fileId)

      setUploads(prev => prev.map(u => 
        u.id === upload.id ? { ...u, status: 'complete', progress: 100 } : u
      ))

      toast.success(`${upload.file.name} uploaded successfully`)
    } catch (error) {
      setUploads(prev => prev.map(u => 
        u.id === upload.id ? { ...u, status: 'error', error: error.message } : u
      ))
      toast.error(`Failed to upload ${upload.file.name}`)
    }
  }

  const { getRootProps, getInputProps, isDragActive } = useDropzone({
    onDrop,
    multiple: true
  })

  const allComplete = uploads.length > 0 && uploads.every(u => u.status === 'complete' || u.status === 'error')

  const handleClose = () => {
    if (allComplete || uploads.length === 0) {
      onComplete()
    }
    onClose()
  }

  return (
    <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-50 p-4">
      <div className="bg-white rounded-2xl w-full max-w-lg overflow-hidden">
        {/* Header */}
        <div className="flex items-center justify-between p-4 border-b border-gray-200">
          <h2 className="text-lg font-semibold text-gray-900">Upload Files</h2>
          <button
            onClick={handleClose}
            className="p-2 hover:bg-gray-100 rounded-lg transition"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* Dropzone */}
        <div className="p-4">
          <div
            {...getRootProps()}
            className={`
              border-2 border-dashed rounded-xl p-8 text-center cursor-pointer transition
              ${isDragActive 
                ? 'border-blue-500 bg-blue-50' 
                : 'border-gray-300 hover:border-blue-400 hover:bg-gray-50'
              }
            `}
          >
            <input {...getInputProps()} />
            <Upload className={`w-12 h-12 mx-auto mb-4 ${isDragActive ? 'text-blue-500' : 'text-gray-400'}`} />
            {isDragActive ? (
              <p className="text-blue-600 font-medium">Drop files here</p>
            ) : (
              <>
                <p className="text-gray-600 font-medium">Drag & drop files here</p>
                <p className="text-sm text-gray-500 mt-1">or click to browse</p>
              </>
            )}
          </div>
        </div>

        {/* Upload List */}
        {uploads.length > 0 && (
          <div className="px-4 pb-4 max-h-64 overflow-y-auto">
            <div className="space-y-2">
              {uploads.map(upload => (
                <div 
                  key={upload.id}
                  className="flex items-center gap-3 p-3 bg-gray-50 rounded-lg"
                >
                  <File className="w-5 h-5 text-gray-500 flex-shrink-0" />
                  <div className="flex-1 min-w-0">
                    <p className="text-sm text-gray-900 truncate">{upload.file.name}</p>
                    <p className="text-xs text-gray-500">{formatFileSize(upload.file.size)}</p>
                    {upload.status === 'uploading' && (
                      <div className="w-full bg-gray-200 rounded-full h-1.5 mt-1">
                        <div 
                          className="bg-blue-600 h-1.5 rounded-full transition-all duration-300"
                          style={{ width: `${upload.progress}%` }}
                        />
                      </div>
                    )}
                  </div>
                  <div className="flex-shrink-0">
                    {upload.status === 'pending' && (
                      <div className="text-gray-400">—</div>
                    )}
                    {upload.status === 'uploading' && (
                      <Loader2 className="w-5 h-5 text-blue-500 animate-spin" />
                    )}
                    {upload.status === 'complete' && (
                      <CheckCircle className="w-5 h-5 text-green-500" />
                    )}
                    {upload.status === 'error' && (
                      <AlertCircle className="w-5 h-5 text-red-500" />
                    )}
                  </div>
                </div>
              ))}
            </div>
          </div>
        )}

        {/* Footer */}
        <div className="p-4 border-t border-gray-200">
          <button
            onClick={handleClose}
            disabled={uploads.some(u => u.status === 'uploading')}
            className="w-full py-2 bg-blue-600 text-white rounded-lg hover:bg-blue-700 disabled:opacity-50 disabled:cursor-not-allowed transition"
          >
            {allComplete ? 'Done' : 'Close'}
          </button>
        </div>
      </div>
    </div>
  )
}

export default UploadArea
