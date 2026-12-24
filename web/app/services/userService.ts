import type { DefaultResponse, User } from '~/utils/types'
import { getTokenCookie } from '~/utils/util'
import { apiFetch } from '~/utils/apiFetch'

export interface UserServiceOptions {
  apiUrl: string | unknown
}

export interface RegisteredUser {
  id: string
  username: string
  email: string
  status?: string
}

/** `data: null` no login = 202: e-mail de confirmação de acesso enviado. */
export interface LoginResponse {
  data: User | null
  message?: string
}

export interface UserService {
  login(email: string | null, password: string | null, tokenGmail?: string | null): Promise<LoginResponse>
  getUser(): Promise<DefaultResponse<User>>
  register(username: string, email: string, password: string, cpf: string, tokenGmail?: string | null): Promise<DefaultResponse<RegisteredUser>>
  linkGoogle(tokenGmail: string): Promise<DefaultResponse<unknown>>
  unlinkGoogle(): Promise<DefaultResponse<unknown>>
}

function authHeaders() {
  return { Authorization: `Bearer ${getTokenCookie().value?.token || ''}` }
}

export default function userService({ apiUrl }: UserServiceOptions): UserService {
  const baseUrl = String(apiUrl)
  return {
    login: (email, password, tokenGmail = null) => apiFetch<LoginResponse>(`${baseUrl}auth/login`, {
      method: 'POST', body: { email, password, tokenGmail, app: 'FINANCES' }
    }),
    getUser: () => apiFetch<DefaultResponse<User>>(`${baseUrl}auth/me`, {
      headers: authHeaders()
    }),
    register: (username, email, password, cpf, tokenGmail = null) => apiFetch<DefaultResponse<RegisteredUser>>(`${baseUrl}auth/register`, {
      method: 'POST',
      body: {
        username,
        email,
        password,
        cpf,
        role: 'FINANCES',
        ...(tokenGmail ? { tokenGmail } : {})
      }
    }),
    linkGoogle: tokenGmail => apiFetch<DefaultResponse<unknown>>(`${baseUrl}auth/google/link`, {
      method: 'POST',
      headers: authHeaders(),
      body: { tokenGmail }
    }),
    unlinkGoogle: () => apiFetch<DefaultResponse<unknown>>(`${baseUrl}auth/google/unlink`, {
      method: 'DELETE',
      headers: authHeaders()
    })
  }
}
