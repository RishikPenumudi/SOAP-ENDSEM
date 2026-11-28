import { createContext, useContext, useState } from 'react'
import { authApi } from '../services/api'

const AuthContext = createContext(null)
export function AuthProvider({ children }) {
  const [token, setToken] = useState(() => localStorage.getItem('parkflow_token'))
  const [user, setUser] = useState(() => JSON.parse(localStorage.getItem('parkflow_user') || 'null'))
  const login = async (credentials) => {
    const { data } = await authApi.login(credentials)
    const jwt = data.token ?? data.jwt ?? data.accessToken
    if (!jwt) throw new Error('The login response did not include a token.')
    localStorage.setItem('parkflow_token', jwt)
    localStorage.setItem('parkflow_user', JSON.stringify(data.user ?? {username: credentials.username}))
    setToken(jwt); setUser(data.user ?? {username: credentials.username})
    return data
  }
  const logout = () => { localStorage.removeItem('parkflow_token'); localStorage.removeItem('parkflow_user'); setToken(null); setUser(null) }
  return <AuthContext.Provider value={{token,user,login,logout,isAuthenticated:!!token}}>{children}</AuthContext.Provider>
}
export const useAuth = () => useContext(AuthContext)
