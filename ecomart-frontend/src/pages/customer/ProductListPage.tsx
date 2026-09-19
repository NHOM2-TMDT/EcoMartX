import React, { useState, useEffect, useRef } from 'react';
import { useSearchParams } from 'react-router-dom';
import {
  SlidersHorizontal,
  Leaf,
  Sparkles,
  PackageX,
  ChevronLeft,
  ChevronRight,
  ChevronDown,
  Check,
  RotateCcw,
  Filter,
} from 'lucide-react';
import { productApi } from '../../services/productApi';
import { usePublicCategories } from '../../hooks/usePublicCategories';
import { usePublicBrands } from '../../hooks/usePublicBrands';
import { usePublicCertifications } from '../../hooks/usePublicCertifications';
import { ProductCard } from '../../components/product/ProductCard';
import { Button } from '../../components/ui/Button';
import { EmptyState } from '../../components/ui/EmptyState';
import { Product, ProductFilterParams, PageResponse } from '../../types';

const SORT_OPTIONS = [
  { value: 'newest', label: 'Mới nhất' },
  { value: 'price_asc', label: 'Giá: Thấp → Cao' },
  { value: 'price_desc', label: 'Giá: Cao → Thấp' },
  { value: 'eco_score_desc', label: 'Eco-Score cao nhất' },
];

export const ProductListPage: React.FC = () => {
  const [searchParams, setSearchParams] = useSearchParams();

  // 1. Unified Filter State
  const [filters, setFilters] = useState<ProductFilterParams>(() => {
    return {
      page: parseInt(searchParams.get('page') || '1', 10),
      pageSize: 12,
      keyword: searchParams.get('keyword') || undefined,
      categoryId: searchParams.get('categoryId')
        ? parseInt(searchParams.get('categoryId')!, 10)
        : undefined,
      brandId: searchParams.get('brandId')
        ? parseInt(searchParams.get('brandId')!, 10)
        : undefined,
      certificationId: searchParams.get('certificationId')
        ? parseInt(searchParams.get('certificationId')!, 10)
        : undefined,
      minPrice: searchParams.get('minPrice')
        ? parseFloat(searchParams.get('minPrice')!)
        : undefined,
      maxPrice: searchParams.get('maxPrice')
        ? parseFloat(searchParams.get('maxPrice')!)
        : undefined,
      minEcoScore: searchParams.get('minEcoScore')
        ? parseInt(searchParams.get('minEcoScore')!, 10)
        : undefined,
      sort: searchParams.get('sort') || 'newest',
    };
  });

  const [products, setProducts] = useState<Product[]>([]);
  const [pagination, setPagination] = useState<PageResponse<Product> | null>(null);
  const [isLoading, setIsLoading] = useState<boolean>(true);
  const [isMobileFilterOpen, setIsMobileFilterOpen] = useState<boolean>(false);
  const [isSortOpen, setIsSortOpen] = useState<boolean>(false);
  const sortRef = useRef<HTMLDivElement>(null);

  // THÊM MỚI: ref tới khu vực danh sách sản phẩm + nhớ trang trước đó
  const productsTopRef = useRef<HTMLElement>(null);
  const prevPageRef = useRef<number>(filters.page || 1);

  // Close custom sort dropdown when clicking outside
  useEffect(() => {
    const handleClickOutside = (event: MouseEvent) => {
      if (sortRef.current && !sortRef.current.contains(event.target as Node)) {
        setIsSortOpen(false);
      }
    };
    document.addEventListener('mousedown', handleClickOutside);
    return () => document.removeEventListener('mousedown', handleClickOutside);
  }, []);

  // THÊM MỚI: đổi trang thì cuộn mượt lên đầu danh sách sản phẩm
  useEffect(() => {
    const currentPage = filters.page || 1;
    if (prevPageRef.current === currentPage) return;
    prevPageRef.current = currentPage;
    productsTopRef.current?.scrollIntoView({ behavior: 'smooth', block: 'start' });
  }, [filters.page]);

  // Metadata Hooks
  const { categories } = usePublicCategories();
  const { brands } = usePublicBrands();
  const { certifications } = usePublicCertifications();

  // 2. Global Debounced Fetching
  useEffect(() => {
    let isMounted = true;
    const controller = new AbortController();
    setIsLoading(true);

    const timer = setTimeout(async () => {
      try {
        const response = await productApi.getProducts(filters, controller.signal);
        if (isMounted) {
          const resAny = response as unknown as {
            data?: unknown;
            pagination?: { totalPages?: number; totalItems?: number; page?: number; pageSize?: number };
          };
          const items: Product[] = Array.isArray(response.data)
            ? (response.data as Product[])
            : response.data?.items || response.data?.content || [];
          setProducts(items);

          if (resAny.pagination) {
            setPagination({
              items,
              pagination: resAny.pagination,
              totalPages: resAny.pagination.totalPages,
              totalElements: resAny.pagination.totalItems,
            } as unknown as PageResponse<Product>);
          } else {
            setPagination((response.data as PageResponse<Product>) || null);
          }
        }
      } catch (error: unknown) {
        if ((error as Error).name !== 'CanceledError' && isMounted) {
          setProducts([]);
        }
      } finally {
        if (isMounted) setIsLoading(false);
      }
    }, 300);

    return () => {
      isMounted = false;
      clearTimeout(timer);
      controller.abort();
    };
  }, [filters]);

  // Sync state to URL
  const updateFilter = (newPartial: Partial<ProductFilterParams>): void => {
    setFilters((prev) => {
      const updated = {
        ...prev,
        ...newPartial,
        page: newPartial.page !== undefined ? newPartial.page : 1,
      };
      const params = new URLSearchParams();
      if (updated.keyword) params.set('keyword', updated.keyword);
      if (updated.categoryId) params.set('categoryId', updated.categoryId.toString());
      if (updated.brandId) params.set('brandId', updated.brandId.toString());
      if (updated.certificationId) params.set('certificationId', updated.certificationId.toString());
      if (updated.minPrice) params.set('minPrice', updated.minPrice.toString());
      if (updated.maxPrice) params.set('maxPrice', updated.maxPrice.toString());
      if (updated.minEcoScore) params.set('minEcoScore', updated.minEcoScore.toString());
      if (updated.sort && updated.sort !== 'newest') params.set('sort', updated.sort);
      if (updated.page && updated.page > 1) params.set('page', updated.page.toString());
      setSearchParams(params, { replace: true });
      return updated;
    });
  };

  const handleResetFilters = (): void => {
    setFilters({ page: 1, pageSize: 12, sort: 'newest' });
    setSearchParams({}, { replace: true });
  };

  const hasActiveFilters =
    !!filters.keyword ||
    !!filters.categoryId ||
    !!filters.brandId ||
    !!filters.certificationId ||
    !!filters.minPrice ||
    !!filters.maxPrice ||
    !!filters.minEcoScore;

  const totalPages = pagination?.pagination?.totalPages ?? pagination?.totalPages ?? 1;
  const totalItems = pagination?.pagination?.totalItems ?? pagination?.totalElements ?? 0;

  return (
    <div className="space-y-4 sm:space-y-8 pb-8 sm:pb-16">
      {/* ── MAIN GRID ──────────────────────────────────────────────── */}
      <div className="grid grid-cols-1 lg:grid-cols-4 gap-4 sm:gap-8">

        {/* Mobile Filter Toggle */}
        <div className="lg:hidden flex items-center justify-between bg-surface p-3 rounded-xl border border-border shadow-sm">
          <button
            type="button"
            onClick={() => setIsMobileFilterOpen(!isMobileFilterOpen)}
            className="inline-flex items-center gap-1.5 text-xs sm:text-sm font-bold text-softdark"
          >
            <Filter className="w-4 h-4 text-primary-600" />
            Bộ Lọc Sinh Thái
            {hasActiveFilters && (
              <span className="w-2 h-2 rounded-full bg-autumn-500 inline-block" />
            )}
          </button>
          <span className="text-[11px] sm:text-xs text-softdark-muted font-semibold">
            {totalItems} sản phẩm
          </span>
        </div>

        {/* ── SIDEBAR ────────────────────────────────────────────── */}
        <aside
          className={`space-y-4 sm:space-y-6 bg-surface p-4 sm:p-5 rounded-xl sm:rounded-2xl border border-border shadow-sm lg:block ${
            isMobileFilterOpen ? 'block' : 'hidden'
          }`}
        >
          {/* Header */}
          <div className="flex items-center justify-between border-b pb-4 border-border">
            <div className="flex items-center gap-2 font-bold text-softdark text-sm">
              <SlidersHorizontal className="w-4 h-4 text-primary-600" />
              Bộ Lọc Sản Phẩm
            </div>
            {hasActiveFilters && (
              <button
                type="button"
                onClick={handleResetFilters}
                className="text-xs font-bold text-primary-700 hover:text-primary-900 flex items-center gap-1 transition-colors"
              >
                <RotateCcw className="w-3 h-3" /> Đặt lại
              </button>
            )}
          </div>

          {/* 1. Category */}
          <FilterSection label="Danh Mục Sinh Thái">
            <FilterOption
              label="Tất cả danh mục"
              active={!filters.categoryId}
              onClick={() => updateFilter({ categoryId: undefined })}
            />
            {categories.map((cat) => (
              <FilterOption
                key={cat.id}
                label={cat.name}
                active={filters.categoryId === cat.id}
                onClick={() =>
                  updateFilter({ categoryId: filters.categoryId === cat.id ? undefined : cat.id })
                }
              />
            ))}
          </FilterSection>

          {/* 2. Brand */}
          <FilterSection label="Thương Hiệu Đối Tác" divider>
            <FilterOption
              label="Tất cả thương hiệu"
              active={!filters.brandId}
              onClick={() => updateFilter({ brandId: undefined })}
            />
            {brands.map((brand) => (
              <FilterOption
                key={brand.id}
                label={brand.name}
                active={filters.brandId === brand.id}
                onClick={() =>
                  updateFilter({ brandId: filters.brandId === brand.id ? undefined : brand.id })
                }
              />
            ))}
          </FilterSection>

          {/* 3. Certifications */}
          <FilterSection
            label="Chứng Nhận Sinh Thái"
            labelIcon={<Sparkles className="w-3.5 h-3.5 text-primary-600" />}
            divider
          >
            <FilterOption
              label="Tất cả chứng nhận"
              active={!filters.certificationId}
              onClick={() => updateFilter({ certificationId: undefined })}
            />
            {certifications.map((cert) => (
              <FilterOption
                key={cert.id}
                label={cert.name}
                active={filters.certificationId === cert.id}
                onClick={() =>
                  updateFilter({
                    certificationId: filters.certificationId === cert.id ? undefined : cert.id,
                  })
                }
              />
            ))}
          </FilterSection>

          {/* 4. Eco-Score */}
          <FilterSection
            label="Điểm Eco-Score Tối Thiểu"
            labelIcon={<Leaf className="w-3.5 h-3.5 text-primary-600" />}
            divider
          >
            <div className="grid grid-cols-5 gap-1 pt-1">
              {[1, 2, 3, 4, 5].map((score) => (
                <button
                  key={score}
                  type="button"
                  onClick={() =>
                    updateFilter({ minEcoScore: filters.minEcoScore === score ? undefined : score })
                  }
                  className={`py-1.5 rounded-xl text-xs font-extrabold transition-all ${
                    filters.minEcoScore === score
                      ? 'bg-primary-700 text-white shadow-sm'
                      : 'bg-primary-50 text-primary-800 hover:bg-primary-100'
                  }`}
                >
                  {score}🌿
                </button>
              ))}
            </div>
          </FilterSection>

          {/* 5. Price Range */}
          <FilterSection label="Khoảng Giá (₫)" divider>
            <div className="grid grid-cols-2 gap-2">
              <input
                type="number"
                placeholder="Từ (₫)"
                min={0}
                step={10000}
                value={filters.minPrice || ''}
                onChange={(e) =>
                  updateFilter({ minPrice: e.target.value ? parseFloat(e.target.value) : undefined })
                }
                className="w-full px-2.5 py-1.5 bg-primary-50/60 border border-border rounded-xl text-xs text-softdark focus:outline-none focus:border-primary-500 transition-colors"
              />
              <input
                type="number"
                placeholder="Đến (₫)"
                min={0}
                step={10000}
                value={filters.maxPrice || ''}
                onChange={(e) =>
                  updateFilter({ maxPrice: e.target.value ? parseFloat(e.target.value) : undefined })
                }
                className="w-full px-2.5 py-1.5 bg-primary-50/60 border border-border rounded-xl text-xs text-softdark focus:outline-none focus:border-primary-500 transition-colors"
              />
            </div>
          </FilterSection>
        </aside>

        {/* ── PRODUCT GRID AREA ──────────────────────────────────── */}
        {/* THÊM MỚI: ref + scroll-mt-20 (chừa chỗ cho header sticky) */}
        <main
          ref={productsTopRef}
          className="lg:col-span-3 space-y-3 sm:space-y-5 scroll-mt-20"
        >
          {/* Sorter bar */}
          <div className="bg-surface p-2.5 sm:p-4 rounded-xl sm:rounded-2xl border border-border shadow-sm flex items-center justify-between gap-2">
            <p className="text-[10px] sm:text-xs font-bold text-softdark-muted shrink-0">
              <span className="text-primary-700 font-extrabold">{products.length}</span>
              <span className="hidden sm:inline">
                {' '}/ <span className="font-extrabold text-softdark">{totalItems}</span>
              </span>
              {' '}sản phẩm
            </p>

            <div className="relative shrink-0" ref={sortRef}>
              <button
                type="button"
                onClick={() => setIsSortOpen(!isSortOpen)}
                className={`flex items-center justify-between gap-1.5 sm:gap-3 px-2.5 py-1.5 sm:px-3.5 sm:py-2 rounded-lg sm:rounded-xl text-[10px] sm:text-xs font-bold transition-all border shadow-xs ${
                  isSortOpen
                    ? 'bg-autumn-50/90 text-autumn-900 border-autumn-400 ring-2 ring-autumn-400/30'
                    : 'bg-surface text-softdark border-border hover:border-autumn-300 hover:bg-autumn-50/40'
                }`}
              >
                <span className="truncate max-w-[110px] sm:max-w-none">
                  {SORT_OPTIONS.find((s) => s.value === (filters.sort || 'newest'))?.label || 'Mới nhất'}
                </span>
                <ChevronDown
                  className={`w-3 h-3 sm:w-3.5 sm:h-3.5 text-autumn-600 transition-transform duration-200 shrink-0 ${
                    isSortOpen ? 'rotate-180 text-autumn-700' : 'text-softdark-muted'
                  }`}
                />
              </button>

              {/* Custom Autumn Dropdown Menu */}
              {isSortOpen && (
                <div className="absolute right-0 top-full mt-1.5 z-30 w-48 sm:w-52 rounded-xl sm:rounded-2xl bg-surface border border-autumn-200/90 shadow-xl shadow-autumn-950/5 p-1.5 space-y-1 backdrop-blur-md animate-in fade-in slide-in-from-top-1 duration-150">
                  {SORT_OPTIONS.map((option) => {
                    const isSelected = (filters.sort || 'newest') === option.value;
                    return (
                      <button
                        key={option.value}
                        type="button"
                        onClick={() => {
                          updateFilter({ sort: option.value });
                          setIsSortOpen(false);
                        }}
                        className={`w-full flex items-center justify-between px-3 py-2 text-[11px] sm:text-xs font-bold rounded-lg sm:rounded-xl transition-all ${
                          isSelected
                            ? 'bg-gradient-to-r from-autumn-100/90 via-autumn-50 to-primary-50/60 text-autumn-900 border border-autumn-300/80 shadow-2xs'
                            : 'text-softdark hover:bg-autumn-50/80 hover:text-autumn-800'
                        }`}
                      >
                        <span>{option.label}</span>
                        {isSelected && <Check className="w-3.5 h-3.5 text-autumn-600 shrink-0" />}
                      </button>
                    );
                  })}
                </div>
              )}
            </div>
          </div>

          {/* Products */}
          {isLoading ? (
            <div className="grid grid-cols-2 lg:grid-cols-3 gap-2.5 sm:gap-6">
              {[1, 2, 3, 4, 5, 6].map((i) => (
                <div
                  key={i}
                  className="bg-surface rounded-xl sm:rounded-3xl p-2.5 sm:p-4 border border-border space-y-2 sm:space-y-3 animate-pulse"
                >
                  <div className="aspect-square bg-primary-100/70 rounded-lg sm:rounded-2xl" />
                  <div className="h-3 sm:h-4 bg-primary-100/70 rounded-lg sm:rounded-xl w-3/4" />
                  <div className="h-2.5 sm:h-3 bg-primary-100/70 rounded-lg sm:rounded-xl w-1/2" />
                  <div className="h-7 sm:h-9 bg-primary-100/70 rounded-lg sm:rounded-2xl mt-2" />
                </div>
              ))}
            </div>
          ) : products.length === 0 ? (
            <EmptyState
              icon={PackageX}
              title="Không tìm thấy sản phẩm phù hợp"
              description="Hãy thử điều chỉnh lại bộ lọc giá, điểm Eco-Score hoặc xóa từ khóa tìm kiếm."
              variant="primary"
              action={
                hasActiveFilters ? (
                  <Button
                    variant="primary"
                    size="sm"
                    onClick={handleResetFilters}
                    className="gap-2"
                  >
                    <RotateCcw className="w-4 h-4" />
                    Xóa tất cả bộ lọc
                  </Button>
                ) : undefined
              }
            />
          ) : (
            <div className="grid grid-cols-2 lg:grid-cols-3 gap-2.5 sm:gap-6">
              {products.map((product) => (
                <ProductCard key={product.id} product={product} />
              ))}
            </div>
          )}

          {/* Pagination */}
          {totalPages > 1 && (
            <div className="flex items-center justify-center gap-1.5 sm:gap-2 pt-3 sm:pt-4 flex-wrap">
              <button
                type="button"
                onClick={() => updateFilter({ page: Math.max(1, (filters.page || 1) - 1) })}
                disabled={(filters.page || 1) <= 1}
                aria-label="Trang trước"
                className="p-1.5 sm:p-2 bg-surface border border-border rounded-lg sm:rounded-xl text-softdark hover:bg-primary-50 hover:border-primary-400 disabled:opacity-40 transition-all"
              >
                <ChevronLeft className="w-3.5 h-3.5 sm:w-4 sm:h-4" />
              </button>

              {Array.from({ length: totalPages }, (_, i) => i + 1).map((p) => (
                <button
                  key={p}
                  type="button"
                  onClick={() => updateFilter({ page: p })}
                  className={`w-7 h-7 sm:w-9 sm:h-9 rounded-lg sm:rounded-xl text-[11px] sm:text-xs font-extrabold transition-all ${
                    (filters.page || 1) === p
                      ? 'bg-primary-700 text-white shadow-md shadow-primary-700/20'
                      : 'bg-surface border border-border text-softdark hover:bg-primary-50 hover:border-primary-400'
                  }`}
                >
                  {p}
                </button>
              ))}

              <button
                type="button"
                onClick={() =>
                  updateFilter({ page: Math.min(totalPages, (filters.page || 1) + 1) })
                }
                disabled={(filters.page || 1) >= totalPages}
                aria-label="Trang tiếp"
                className="p-1.5 sm:p-2 bg-surface border border-border rounded-lg sm:rounded-xl text-softdark hover:bg-primary-50 hover:border-primary-400 disabled:opacity-40 transition-all"
              >
                <ChevronRight className="w-3.5 h-3.5 sm:w-4 sm:h-4" />
              </button>
            </div>
          )}
        </main>
      </div>
    </div>
  );
};

export default ProductListPage;

// ─── Sub-components ──────────────────────────────────────────────────────────

interface FilterSectionProps {
  label: string;
  labelIcon?: React.ReactNode;
  divider?: boolean;
  children: React.ReactNode;
}

const FilterSection: React.FC<FilterSectionProps> = ({ label, labelIcon, divider, children }) => (
  <div className={`space-y-2.5 ${divider ? 'border-t pt-4 border-border' : ''}`}>
    <label className="flex items-center gap-1.5 text-xs font-extrabold text-softdark uppercase tracking-wider">
      {labelIcon}
      {label}
    </label>
    <div className="space-y-1 max-h-48 overflow-y-auto pr-1 text-xs">
      {children}
    </div>
  </div>
);

interface FilterOptionProps {
  label: string;
  active: boolean;
  onClick: () => void;
}

const FilterOption: React.FC<FilterOptionProps> = ({ label, active, onClick }) => (
  <button
    type="button"
    onClick={onClick}
    className={`w-full text-left px-2.5 py-1.5 rounded-xl transition-all flex items-center justify-between font-semibold ${
      active
        ? 'bg-primary-100 text-primary-800 font-extrabold'
        : 'text-softdark-muted hover:bg-primary-50 hover:text-softdark'
    }`}
  >
    <span className="truncate">{label}</span>
    {active && <span className="w-2 h-2 rounded-full bg-primary-700 shrink-0" />}
  </button>
);