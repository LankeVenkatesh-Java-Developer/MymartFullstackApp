import { useRef, useState } from 'react'
import { Swiper, SwiperSlide } from 'swiper/react'
import { Autoplay, Navigation, Pagination, EffectFade } from 'swiper/modules'
import { ChevronLeft, ChevronRight } from 'lucide-react'
import 'swiper/css'
import 'swiper/css/effect-fade'
import 'swiper/css/pagination'
import 'swiper/css/navigation'

const FALLBACK_IMAGE = 'https://images.unsplash.com/photo-1607082348824-0a96f2a4b9da?w=1600&q=80'

const BannerCarousel = ({ banners }) => {
  const prevRef = useRef(null)
  const nextRef = useRef(null)
  const [failedImages, setFailedImages] = useState(() => new Set())

  if (!banners || banners.length === 0) return null

  const markFailed = (id) => {
    setFailedImages((prev) => new Set(prev).add(id))
  }

  const single = banners.length === 1

  return (
    <div className="relative group">
      <Swiper
        modules={[Autoplay, Navigation, Pagination, EffectFade]}
        effect="fade"
        loop={!single}
        speed={700}
        autoplay={single ? false : { delay: 4500, disableOnInteraction: false, pauseOnMouseEnter: true }}
        pagination={{ clickable: true, dynamicBullets: true }}
        onBeforeInit={(swiper) => {
          swiper.params.navigation.prevEl = prevRef.current
          swiper.params.navigation.nextEl = nextRef.current
        }}
        className="banner-swiper"
      >
        {banners.map((banner) => {
          const src = failedImages.has(banner.id) ? FALLBACK_IMAGE : banner.imageUrl
          const content = (
            <div className="relative w-full h-[280px] sm:h-[380px] lg:h-[460px] overflow-hidden bg-secondary-100 dark:bg-secondary-800">
              <img
                src={src}
                alt={banner.title || 'Promotional banner'}
                className="w-full h-full object-cover"
                loading="lazy"
                onError={() => markFailed(banner.id)}
              />
              {(banner.title || banner.description) && (
                <div className="absolute inset-0 bg-gradient-to-t from-black/60 via-black/10 to-transparent flex flex-col justify-end p-6 sm:p-10">
                  {banner.title && (
                    <h2 className="text-white text-2xl sm:text-4xl font-bold mb-2 drop-shadow-lg">
                      {banner.title}
                    </h2>
                  )}
                  {banner.description && (
                    <p className="text-white/90 text-sm sm:text-lg max-w-2xl drop-shadow">
                      {banner.description}
                    </p>
                  )}
                </div>
              )}
            </div>
          )
          return (
            <SwiperSlide key={banner.id}>
              {banner.redirectUrl ? (
                <a href={banner.redirectUrl} className="block">
                  {content}
                </a>
              ) : (
                content
              )}
            </SwiperSlide>
          )
        })}
      </Swiper>

      {!single && (
        <>
          <button
            ref={prevRef}
            aria-label="Previous slide"
            className="absolute left-3 top-1/2 -translate-y-1/2 z-10 w-10 h-10 rounded-full bg-white/80 dark:bg-secondary-800/80 shadow-md flex items-center justify-center text-text-primary hover:bg-white dark:hover:bg-secondary-700 transition-opacity opacity-0 group-hover:opacity-100 focus:opacity-100"
          >
            <ChevronLeft className="h-5 w-5" />
          </button>
          <button
            ref={nextRef}
            aria-label="Next slide"
            className="absolute right-3 top-1/2 -translate-y-1/2 z-10 w-10 h-10 rounded-full bg-white/80 dark:bg-secondary-800/80 shadow-md flex items-center justify-center text-text-primary hover:bg-white dark:hover:bg-secondary-700 transition-opacity opacity-0 group-hover:opacity-100 focus:opacity-100"
          >
            <ChevronRight className="h-5 w-5" />
          </button>
        </>
      )}
    </div>
  )
}

export default BannerCarousel
