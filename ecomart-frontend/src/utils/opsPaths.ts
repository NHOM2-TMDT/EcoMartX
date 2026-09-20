export const getOpsBasePath = (role?: string | null): string => {
  return role === 'ADMIN' ? '/admin' : '/manager';
};

export default getOpsBasePath;
