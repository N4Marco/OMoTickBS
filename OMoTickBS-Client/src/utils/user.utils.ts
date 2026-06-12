const DEFAULT_INITIALS = 'U'

export function getNameInitials(
  name?: string | null,
  fallback = DEFAULT_INITIALS
) {
  const trimmedName = name?.trim()

  if (!trimmedName) {
    return fallback
  }

  const initials = trimmedName
    .split(/\s+/)
    .filter(Boolean)
    .slice(0, 2)
    .map((part) => part[0])
    .join('')
    .toUpperCase()

  return initials || fallback
}
