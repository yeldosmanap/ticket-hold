import { reactive, computed } from 'vue'
import { UserManager, WebStorageStateStore } from 'oidc-client-ts'

/*
 * Вход через OAuth2 / OpenID Connect (Authorization Code + PKCE).
 * Используется стандартная OIDC-библиотека, а не keycloak-js: фронт знает только адрес issuer'а и client_id.
 */
const authority = import.meta.env.VITE_OIDC_AUTHORITY || 'http://localhost:8081/realms/tickethold'
const clientId = import.meta.env.VITE_OIDC_CLIENT_ID || 'tickethold-frontend'

export const userManager = new UserManager({
  authority,
  client_id: clientId,
  redirect_uri: `${window.location.origin}/callback`,
  post_logout_redirect_uri: `${window.location.origin}/`,
  response_type: 'code',
  scope: 'openid profile email',
  // Обновление access token по refresh token до истечения срока
  automaticSilentRenew: true,
  userStore: new WebStorageStateStore({ store: window.sessionStorage }),
})

// session: { header: 'Bearer ...', username, role: 'USER' | 'ADMIN' | null }
export const auth = reactive({ session: null })

export const isLoggedIn = computed(() => !!auth.session)
export const isAdmin = computed(() => auth.session?.role === 'ADMIN')
export const isUser = computed(() => auth.session?.role === 'USER')

/** Достаёт username и роль из access token (claim "roles" добавляет mapper в realm Keycloak). */
export function decodeJwt(token) {
  try {
    const payload = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/')
    const json = decodeURIComponent(
      atob(payload)
        .split('')
        .map((c) => '%' + c.charCodeAt(0).toString(16).padStart(2, '0'))
        .join(''),
    )
    const claims = JSON.parse(json)
    const raw = [claims.roles, claims.realm_access?.roles, claims.authorities, claims.scope]
      .flatMap((v) => (Array.isArray(v) ? v : typeof v === 'string' ? v.split(' ') : []))
      .map((r) => String(r).replace(/^(ROLE_|SCOPE_)/, '').toUpperCase())
    const role = raw.includes('ADMIN') ? 'ADMIN' : raw.includes('USER') ? 'USER' : null
    return { username: claims.preferred_username || claims.sub, role, exp: claims.exp }
  } catch {
    return null
  }
}

function toSession(user) {
  if (!user || user.expired) return null
  const claims = decodeJwt(user.access_token) ?? {}
  return {
    header: `Bearer ${user.access_token}`,
    username: user.profile?.preferred_username ?? claims.username,
    role: claims.role,
  }
}

userManager.events.addUserLoaded((user) => (auth.session = toSession(user)))
userManager.events.addUserUnloaded(() => (auth.session = null))
userManager.events.addAccessTokenExpired(() => (auth.session = null))
userManager.events.addSilentRenewError((e) => console.warn('Не удалось обновить токен', e))

/** Восстановление сессии из sessionStorage при загрузке страницы. Роутер ждёт его перед переходами. */
export const authReady = userManager
  .getUser()
  .then((user) => (auth.session = toSession(user)))
  .catch(() => (auth.session = null))

/** Переход на страницу входа Keycloak. После входа вернёмся на redirect. */
export function login(redirect = '/') {
  return userManager.signinRedirect({ state: { redirect } })
}

/** Обработка ответа Keycloak на /callback: обмен code на токены (с PKCE verifier). */
export async function completeLogin() {
  const user = await userManager.signinRedirectCallback()
  auth.session = toSession(user)
  return user.state?.redirect || '/'
}

/** Локальный выход: забыть токены в браузере (например, после 401). */
export async function logout() {
  auth.session = null
  await userManager.removeUser()
}

/** Полный выход: завершить SSO-сессию в Keycloak и вернуться на главную. */
export function logoutEverywhere() {
  auth.session = null
  return userManager.signoutRedirect()
}
