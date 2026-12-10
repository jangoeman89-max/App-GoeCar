import React from 'react';
import { AlertCircle, CheckCircle2, Wrench, Wifi, WifiOff } from 'lucide-react';
import { FaultStatus, getStatusLabel } from '../types/fault';

export function getStatusAccentBarClass(status: FaultStatus): string {
  switch (status) {
    case 'open':
      return 'bg-[#F87171]';
    case 'in_onderzoek':
      return 'bg-[#F5B400]';
    case 'opgelost':
      return 'bg-[#34D399]';
  }
}

export function StatusBadge({ status }: { status: FaultStatus }) {
  const styles: Record<
    FaultStatus,
    { container: string; icon: React.ReactNode }
  > = {
    open: {
      container: 'bg-[#42181A] text-[#FCA5A5] border-[#B3261E]/70',
      icon: <AlertCircle className="h-3.5 w-3.5 shrink-0" />,
    },
    in_onderzoek: {
      container: 'bg-[#3B2A08] text-[#FCD34D] border-[#F5B400]/60',
      icon: <Wrench className="h-3.5 w-3.5 shrink-0" />,
    },
    opgelost: {
      container: 'bg-[#0F3524] text-[#6EE7B7] border-[#10B981]/50',
      icon: <CheckCircle2 className="h-3.5 w-3.5 shrink-0" />,
    },
  };

  const current = styles[status];

  return (
    <span
      className={`inline-flex items-center gap-1.5 rounded-full border px-2.5 py-1 text-xs font-bold tracking-tight whitespace-nowrap ${current.container}`}
    >
      {current.icon}
      {getStatusLabel(status)}
    </span>
  );
}

export function DtcCodeBadge({ code }: { code: string }) {
  return (
    <span className="inline-flex items-center rounded-lg border border-[#F5B400]/80 bg-[#F5B400]/15 px-2.5 py-1 font-mono text-[13px] font-bold tracking-wide text-[#F5B400]">
      {code.toUpperCase()}
    </span>
  );
}

export function SystemTag({ system }: { system: string }) {
  return (
    <span className="inline-flex items-center rounded-lg border border-[#3B6BB8]/50 bg-[#1A345B] px-2.5 py-1 text-xs font-semibold text-[#D6E6FF]">
      {system}
    </span>
  );
}

export function LicensePlateTag({ plate }: { plate: string }) {
  return (
    <span className="inline-flex items-center overflow-hidden rounded-md border border-[#151C22] bg-[#F7C932] shadow-xs">
      <span className="flex items-center justify-center bg-[#003399] px-1.5 py-1 text-[9px] font-bold leading-none text-white">
        NL
      </span>
      <span className="px-2 py-0.5 font-mono text-xs font-bold tracking-wider text-[#151C22]">
        {plate.toUpperCase()}
      </span>
    </span>
  );
}

export function OnlineStatusPill({ isOnline }: { isOnline: boolean }) {
  return (
    <span
      title={isOnline ? 'Verbonden met internet' : 'Offline modus actief (lokale opslag)'}
      className={`inline-flex items-center gap-1.5 rounded-full border px-2.5 py-1 text-[11px] font-semibold tracking-wide transition-colors ${
        isOnline
          ? 'border-emerald-500/35 bg-emerald-950/60 text-emerald-300'
          : 'border-amber-500/45 bg-amber-950/70 text-amber-300'
      }`}
    >
      {isOnline ? (
        <>
          <Wifi className="h-3 w-3 shrink-0" />
          <span>Online</span>
        </>
      ) : (
        <>
          <WifiOff className="h-3 w-3 shrink-0" />
          <span>Offline</span>
        </>
      )}
    </span>
  );
}

export function SectionHeader({
  title,
  icon,
}: {
  title: string;
  icon: React.ReactNode;
}) {
  return (
    <div className="flex items-center gap-2">
      <span className="text-[#8BB7FF]">{icon}</span>
      <h2 className="font-display text-sm font-bold tracking-tight text-[#EAF0F5]">
        {title}
      </h2>
    </div>
  );
}
