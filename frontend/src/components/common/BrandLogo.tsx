import React from 'react';
import { Link } from 'react-router-dom';
import { Activity } from 'lucide-react';

export const BrandLogo: React.FC<{ to?: string }> = ({ to = '/' }) => (
  <Link to={to} className="inline-flex items-center gap-2.5 group">
    <div className="flex h-8 w-8 items-center justify-center rounded-lg bg-[#635BFF] text-white shadow-sm transition-transform group-hover:scale-105">
      <Activity className="h-4 w-4 stroke-[2.5]" />
    </div>
    <span className="text-base font-bold tracking-tight text-[#0F172A]">
      Event<span className="text-[#635BFF]">Pulse</span>
    </span>
  </Link>
);
