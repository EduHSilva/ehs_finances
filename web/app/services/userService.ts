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
  changePassword(currentPassword: string, newPassword: string): Promise<DefaultResponse<User>>
}

function authHeaders() {
  return { Authorization: `Bearer ${getTokenCookie().value?.token || ''}` }
}

export default function userService({ apiUrl }: UserServiceOptions): UserService {
  const baseUrl = String(apiUrl)
  return {
    login: (email, password, tokenGmail = null) => {
      // Envia apenas o que foi informado: no login normal vai e-mail/CPF + senha; no
      // Google puro só o token; no vínculo pelo login vai tokenGmail + senha (sem email).
      const body: Record<string, unknown> = { app: 'FINANCES' }
      const identifier = email?.trim()
      if (identifier) body.email = identifier
      if (password != null) body.password = password
      if (tokenGmail) body.tokenGmail = tokenGmail
      return apiFetch<LoginResponse>(`${baseUrl}auth/login`, {
        method: 'POST', body
      })
    },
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
    }),
    changePassword: (currentPassword, newPassword) => apiFetch<DefaultResponse<User>>(`${baseUrl}auth/password`, {
      method: 'PUT',
      headers: authHeaders(),
      body: { currentPassword, newPassword }
    })
  }
}
