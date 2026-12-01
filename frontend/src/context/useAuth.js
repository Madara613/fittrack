import { useContext } from 'react'
import { AuthContext } from './authContextDef'

/**
 * Hook to access the current authentication context.
 *
 * @returns {{
 *   token: string|null,
 *   user: { userId: string|number, name: string, email: string }|null,
 *   login: (authData: object) => boolean,
 *   logout: () => void,
 *   isAuthenticated: boolean,
 *   isTokenValid: () => boolean
 * }}
 */
export function useAuth() {
  const context = useContext(AuthContext)
  if (!context) {
    throw new Error('useAuth must be used within an AuthProvider')
  }
  return context
}
