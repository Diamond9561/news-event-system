export function roleHome(roleCode) {
  const homeMap = {
    EDITOR: '/admin/editor',
    REVIEWER: '/admin/review',
    ADMIN: '/admin/dashboard',
    ANALYST: '/admin/analytics',
    USER: '/profile',
  }
  return homeMap[roleCode] || '/'
}
