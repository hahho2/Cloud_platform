import { Link } from 'react-router-dom'
import { ChevronRight, Home } from 'lucide-react'

const Breadcrumb = ({ items = [] }) => {
  if (items.length === 0) return null

  return (
    <nav className="flex items-center gap-1 text-sm mt-1">
      <Link 
        to="/"
        className="flex items-center gap-1 text-gray-500 hover:text-blue-600 transition"
      >
        <Home className="w-4 h-4" />
        <span>My Drive</span>
      </Link>
      
      {items.map((item, index) => (
        <div key={item.id} className="flex items-center gap-1">
          <ChevronRight className="w-4 h-4 text-gray-400" />
          {index === items.length - 1 ? (
            <span className="text-gray-900 font-medium">{item.name}</span>
          ) : (
            <Link
              to={`/folder/${item.id}`}
              className="text-gray-500 hover:text-blue-600 transition"
            >
              {item.name}
            </Link>
          )}
        </div>
      ))}
    </nav>
  )
}

export default Breadcrumb
