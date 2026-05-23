import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/store/user'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/', redirect: '/login' },
    {
      path: '/login',
      name: 'Login',
      component: () => import('@/views/auth/Login.vue'),
      meta: { public: true }
    },
    {
      path: '/register',
      name: 'Register',
      component: () => import('@/views/auth/Register.vue'),
      meta: { public: true }
    },
    {
      path: '/admin',
      component: () => import('@/layouts/AdminLayout.vue'),
      meta: { role: 'ROLE_ADMIN' },
      children: [
        { path: '', redirect: '/admin/dashboard' },
        { path: 'dashboard', name: 'Dashboard', component: () => import('@/views/admin/Dashboard.vue') },
        { path: 'users', name: 'UserManage', component: () => import('@/views/admin/UserManage.vue') },
        { path: 'drivers', name: 'DriverManage', component: () => import('@/views/admin/DriverManage.vue') },
        { path: 'orders', name: 'OrderManage', component: () => import('@/views/admin/OrderManage.vue') },
        { path: 'dispatch', name: 'DispatchManage', component: () => import('@/views/admin/DispatchManage.vue') },
        { path: 'warehouses', name: 'WarehouseManage', component: () => import('@/views/admin/WarehouseManage.vue') },
        { path: 'vehicles', name: 'VehicleManage', component: () => import('@/views/admin/VehicleManage.vue') },
        { path: 'statistics', name: 'Statistics', component: () => import('@/views/admin/Statistics.vue') },
        { path: 'anomalies', name: 'AnomalyManage', component: () => import('@/views/admin/AnomalyManage.vue') },
        { path: 'system', name: 'SystemConfig', component: () => import('@/views/admin/SystemConfig.vue') }
      ]
    },
    {
      path: '/user',
      component: () => import('@/layouts/UserLayout.vue'),
      meta: { role: 'ROLE_USER' },
      children: [
        { path: '', redirect: '/user/home' },
        { path: 'home', name: 'UserHome', component: () => import('@/views/user/Home.vue') },
        { path: 'place-order', name: 'PlaceOrder', component: () => import('@/views/user/PlaceOrder.vue') },
        { path: 'orders', name: 'MyOrders', component: () => import('@/views/user/MyOrders.vue') },
        { path: 'orders/:id', name: 'OrderDetail', component: () => import('@/views/user/OrderDetail.vue') },
        { path: 'addresses', name: 'AddressManage', component: () => import('@/views/user/AddressManage.vue') },
        { path: 'profile', name: 'UserProfile', component: () => import('@/views/user/Profile.vue') }
      ]
    },
    {
      path: '/driver',
      component: () => import('@/layouts/DriverLayout.vue'),
      meta: { role: 'ROLE_DRIVER' },
      children: [
        { path: '', redirect: '/driver/tasks' },
        { path: 'tasks', name: 'DriverTasks', component: () => import('@/views/driver/TaskList.vue') },
        { path: 'orders/:id', name: 'DriverOrderDetail', component: () => import('@/views/driver/OrderDetail.vue') },
        { path: 'anomaly/:orderId', name: 'AnomalyReport', component: () => import('@/views/driver/AnomalyReport.vue') },
        { path: 'performance', name: 'Performance', component: () => import('@/views/driver/Performance.vue') },
        { path: 'profile', name: 'DriverProfile', component: () => import('@/views/driver/Profile.vue') }
      ]
    },
    { path: '/:pathMatch(.*)*', redirect: '/login' }
  ]
})

const roleHomeMap: Record<string, string> = {
  ROLE_ADMIN: '/admin',
  ROLE_USER: '/user',
  ROLE_DRIVER: '/driver'
}

router.beforeEach((to, _from, next) => {
  const userStore = useUserStore()
  if (to.meta.public) {
    if (userStore.token && roleHomeMap[userStore.role]) {
      return next(roleHomeMap[userStore.role])
    }
    return next()
  }
  if (!userStore.token) return next('/login')
  const requiredRole = to.meta.role as string | undefined
  if (requiredRole && userStore.role !== requiredRole) {
    return next(roleHomeMap[userStore.role] || '/login')
  }
  next()
})

export default router
