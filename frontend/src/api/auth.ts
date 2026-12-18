import { useMutation } from '@tanstack/react-query'
import { apiSend } from './client'
import { saveSession, type AppRole, type Session } from './session'

interface TokenResponse {
  accessToken: string
  refreshToken: string
  username: string
  role: AppRole
}

export function useLogin() {
  return useMutation({
    mutationFn: (input: { username: string; password: string }) =>
      apiSend<TokenResponse>('POST', '/api/auth/login', input, { auth: false }),
    onSuccess: (token) => {
      const session: Session = {
        username: token.username,
        role: token.role,
        accessToken: token.accessToken,
        refreshToken: token.refreshToken,
      }
      saveSession(session)
    },
  })
}
