import React from 'react';

interface CardProps extends React.HTMLAttributes<HTMLDivElement> {
  children: React.ReactNode;
  className?: string;
  hover?: boolean;
}

export const Card: React.FC<CardProps> = ({ children, className = '', hover = false, ...rest }) => {
  return (
    <div
      className={`rounded-xl border border-slate-200/90 bg-white shadow-card ${
        hover ? 'transition-all duration-200 hover:-translate-y-0.5 hover:shadow-elevated hover:border-slate-300/90' : ''
      } ${className}`}
      {...rest}
    >
      {children}
    </div>
  );
};
