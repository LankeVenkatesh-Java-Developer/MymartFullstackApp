import { Megaphone } from 'lucide-react'

const CATEGORY_STYLES = {
  PROMOTIONAL: 'bg-accent-100 text-accent-800 dark:bg-accent-900/60 dark:text-accent-300',
  IMPORTANT: 'bg-error/10 text-error',
  DELIVERY: 'bg-primary-100 text-primary-800 dark:bg-primary-900/60 dark:text-primary-300',
  PLATFORM: 'bg-secondary-200 text-secondary-800 dark:bg-secondary-700 dark:text-secondary-200',
  GENERAL: 'bg-secondary-100 text-secondary-700 dark:bg-secondary-800 dark:text-secondary-300',
}

const AnnouncementTicker = ({ announcements }) => {
  if (!announcements || announcements.length === 0) return null

  // Duplicate the list so the -50% translate loops seamlessly
  const items = [...announcements, ...announcements]

  return (
    <div
      className="bg-primary-700 dark:bg-primary-900 text-white overflow-hidden"
      role="region"
      aria-label="Announcements"
    >
      <div className="flex items-center">
        <div className="flex-shrink-0 flex items-center gap-2 px-4 py-2 bg-primary-800 dark:bg-primary-950 font-semibold text-sm">
          <Megaphone className="h-4 w-4" />
          <span className="hidden sm:inline">Announcements</span>
        </div>
        <div className="overflow-hidden flex-1">
          <div className="ticker-track py-2">
            {items.map((a, idx) => {
              const style = CATEGORY_STYLES[a.category] || CATEGORY_STYLES.GENERAL
              const inner = (
                <span className="flex items-center gap-2 px-6 whitespace-nowrap text-sm">
                  <span className={`px-2 py-0.5 rounded text-xs font-semibold uppercase tracking-wide ${style}`}>
                    {a.category}
                  </span>
                  {a.title && <span className="font-medium">{a.title}:</span>}
                  <span>{a.message}</span>
                </span>
              )
              return a.redirectUrl ? (
                <a
                  key={`${a.id}-${idx}`}
                  href={a.redirectUrl}
                  className="hover:underline"
                  tabIndex={idx < announcements.length ? 0 : -1}
                >
                  {inner}
                </a>
              ) : (
                <span key={`${a.id}-${idx}`}>{inner}</span>
              )
            })}
          </div>
        </div>
      </div>
    </div>
  )
}

export default AnnouncementTicker
