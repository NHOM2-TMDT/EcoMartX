import React from 'react';
import { LucideIcon } from 'lucide-react';

export interface EmptyStateProps {
  icon?: LucideIcon | React.ComponentType<{ className?: string }>;
  title: string;
  description?: string;
  variant?: 'primary' | 'secondary' | string;
  action?: React.ReactNode;
  className?: string;
}

export const EmptyState: React.FC<EmptyStateProps> = ({
  icon: Icon,
  title,
  description,
  action,
  className = '',
}) => {
  return (
    <div className={`p-8 sm:p-12 text-center bg-surface border border-border rounded-3xl space-y-4 max-w-xl mx-auto shadow-xs ${className}`}>
      {Icon && (
        <div className="w-16 h-16 mx-auto rounded-2xl bg-primary-100/70 text-primary-700 flex items-center justify-center">
          <Icon className="w-8 h-8 stroke-[1.75]" />
        </div>
      )}
      <div className="space-y-1.5">
        <h3 className="text-base sm:text-lg font-bold text-softdark">{title}</h3>
        {description && (
          <p className="text-xs sm:text-sm text-softdark-muted leading-relaxed max-w-md mx-auto">
            {description}
          </p>
        )}
      </div>
      {action && <div className="pt-2 flex justify-center">{action}</div>}
    </div>
  );
};

export default EmptyState;
