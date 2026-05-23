import request from '@/utils/request'

export const authApi = {
  login: (data: { username: string; password: string }) =>
    request.post('/api/auth/login', data),

  register: (data: { username: string; password: string; realName?: string; role?: string; idCard?: string; workArea?: string }) =>
    request.post('/api/auth/register', data),

  logout: () =>
    request.post('/api/auth/logout'),

  changePassword: (data: { oldPassword: string; newPassword: string }) =>
    request.put('/api/auth/password', data)
}
