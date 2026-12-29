import { Navigate, type RouteObject, useRoutes } from 'react-router-dom';
import Layout from '@/layout';
import { AccessStateView } from '@/platform/access/AccessStateView';
import { PAGE_ROUTE } from '@/constants/routes';
import { usePageMenus } from '@/hooks/usePageMenus';
import { createAccessibleRoutes } from './routeBuilder';
import { APP_PAGE_ROUTE_TREE } from './pageRegistry';
import { ROOT_ROUTES } from './rootRoutes';
import { AppStateView } from '@/components/AppStateView';
import { getEmptyEntry } from '@/utils/route';

/** 权限就绪后进入首个可访问的内部页面，空工程无需注册占位路由。 */
function PageEntryRedirect() {
  const { state, firstAccessiblePath, menuRoutes } = usePageMenus();
  if (state !== 'ready') return <AccessStateView state={state} />;
  if (firstAccessiblePath) return <Navigate to={firstAccessiblePath} replace />;
  return <AppStateView {...getEmptyEntry(APP_PAGE_ROUTE_TREE, menuRoutes)} />;
}

const routeList: RouteObject[] = [{
  path: '/',
  children: [{ path: PAGE_ROUTE, element: <Layout />, children: [{ index: true, element: <PageEntryRedirect /> }, ...createAccessibleRoutes(APP_PAGE_ROUTE_TREE)] }, ...ROOT_ROUTES, { index: true, element: <Navigate to={`/${PAGE_ROUTE}`} replace /> }, { path: '*', element: <div>未找到页面</div> }],
}];

const Routes = () => useRoutes(routeList);
export { Routes, routeList };
