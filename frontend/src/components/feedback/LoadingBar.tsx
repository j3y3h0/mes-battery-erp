import { useIsFetching } from '@tanstack/react-query'

export function LoadingBar() {
  const fetching = useIsFetching()
  if (fetching === 0) return null
  return <div className="loading-bar" role="progressbar" aria-label="불러오는 중" />
}
