/**
 * Lightweight skeleton primitives with shimmer animation.
 * Use while real content is loading for a perceived-performance boost.
 */

export const Skeleton = ({ className = '' }) => (
  <div className={`skeleton ${className}`} />
)

export const ProductCardSkeleton = () => (
  <div className="card overflow-hidden">
    <Skeleton className="aspect-square w-full rounded-none" />
    <div className="p-4 space-y-3">
      <Skeleton className="h-3 w-1/3" />
      <Skeleton className="h-4 w-full" />
      <Skeleton className="h-4 w-2/3" />
      <div className="flex items-center gap-1">
        {[...Array(5)].map((_, i) => <Skeleton key={i} className="h-4 w-4 rounded-full" />)}
        <Skeleton className="h-3 w-10 ml-2" />
      </div>
      <Skeleton className="h-6 w-1/2" />
    </div>
  </div>
)

export const ProductGridSkeleton = ({ count = 8 }) => (
  <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-6">
    {[...Array(count)].map((_, i) => <ProductCardSkeleton key={i} />)}
  </div>
)

export const CategoryCardSkeleton = () => (
  <div className="card overflow-hidden">
    <Skeleton className="aspect-square w-full rounded-none" />
    <div className="p-3 space-y-2">
      <Skeleton className="h-4 w-3/4 mx-auto" />
      <Skeleton className="h-3 w-1/2 mx-auto" />
    </div>
  </div>
)

export const CategoryGridSkeleton = ({ count = 12 }) => (
  <div className="grid grid-cols-2 sm:grid-cols-3 md:grid-cols-4 lg:grid-cols-5 xl:grid-cols-6 gap-4 md:gap-6">
    {[...Array(count)].map((_, i) => <CategoryCardSkeleton key={i} />)}
  </div>
)

export const HomePageSkeleton = () => (
  <div className="min-h-screen">
    {/* Hero skeleton */}
    <Skeleton className="h-[280px] sm:h-[380px] lg:h-[460px] w-full rounded-none" />
    {/* Benefits skeleton */}
    <div className="max-w-7xl mx-auto px-4 py-12">
      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-6">
        {[...Array(4)].map((_, i) => (
          <div key={i} className="flex items-center space-x-4 p-4 bg-secondary-50 dark:bg-secondary-800 rounded-lg">
            <Skeleton className="h-12 w-12 rounded-lg" />
            <div className="space-y-2 flex-1">
              <Skeleton className="h-4 w-2/3" />
              <Skeleton className="h-3 w-full" />
            </div>
          </div>
        ))}
      </div>
    </div>
    {/* Categories skeleton */}
    <div className="max-w-7xl mx-auto px-4 py-12">
      <Skeleton className="h-8 w-56 mb-8" />
      <CategoryGridSkeleton count={12} />
    </div>
    {/* Products skeleton */}
    <div className="bg-secondary-50 dark:bg-secondary-800 py-12">
      <div className="max-w-7xl mx-auto px-4">
        <Skeleton className="h-8 w-64 mb-8" />
        <ProductGridSkeleton count={8} />
      </div>
    </div>
  </div>
)
