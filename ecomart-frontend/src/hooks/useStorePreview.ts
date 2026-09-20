import { useCallback } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { useAuth } from '../providers/AuthProvider';

export const useStorePreview = () => {
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();
  const { isAdmin } = useAuth();

  const isPreview = searchParams.get('preview') === '1';

  const dashboardPath = isAdmin ? '/admin' : '/manager';

  const exitPreview = useCallback(() => {
    navigate(dashboardPath, { replace: true });
  }, [navigate, dashboardPath]);

  return { isPreview, dashboardPath, exitPreview };
};

export default useStorePreview;