import { resolvePageRouteTree } from '@/utils/pageRouteTree';
import { createAccessibleNavigation, getEmptyEntry } from '@/utils/route';

/** 验证空工程、隐藏页和仅外链菜单均不会误报无权限。 */
test('空入口按菜单内容提示', () => {
  for (const items of [[], [{ path: 'hidden', label: '隐藏', visible: false }], [{ path: 'folder', label: '目录', children: [] }]]) {
    expect(getEmptyEntry(resolvePageRouteTree(items, 'page'), []).title).toBe('当前应用暂无页面');
  }
  const tree = resolvePageRouteTree([{ path: 'https://example.com', label: '文档' }], 'page');
  const nav = createAccessibleNavigation(() => true, tree);
  expect(nav.firstAccessiblePath).toBeUndefined();
  expect(getEmptyEntry(tree, nav.menuRoutes).title).toBe('请从菜单打开外部链接');
});

/** 验证继承权限的目录不会暴露受限入口，业务可以自行使用 home。 */
test('默认入口随权限变化', () => {
  const tree = resolvePageRouteTree([{
    path: 'portal', label: '门户', resourceKey: 'portal', children: [{ path: 'home', label: '首页' }],
  }], 'page');
  const denied = createAccessibleNavigation(() => false, tree);
  expect(denied.firstAccessiblePath).toBeUndefined();
  expect(getEmptyEntry(tree, denied.menuRoutes).status).toBe('forbidden');
  expect(createAccessibleNavigation(() => true, tree).firstAccessiblePath).toBe('/page/portal/home');
});
