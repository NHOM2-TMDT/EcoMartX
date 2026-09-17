const BLOCKED_PREVIEW_PREFIXES = ['/cart', '/checkout', '/login', '/register', '/admin', '/manager'];

export const isStaffStorePreviewPathBlocked = (pathname: string): boolean =>
  BLOCKED_PREVIEW_PREFIXES.some((prefix) => pathname.startsWith(prefix));
