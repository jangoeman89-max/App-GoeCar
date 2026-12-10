import { useCallback, useEffect, useMemo, useState } from 'react';
import { useLiveQuery } from 'dexie-react-hooks';
import {
  db,
  deleteFaultById,
  ensureInitialSeedIfNeeded,
  saveFaultRecord,
  updateFaultStatusById,
} from './data/db';
import { useOnlineStatus } from './hooks/useOnlineStatus';
import { FaultFilterState, FaultRecord, FaultStatus } from './types/fault';
import {
  matchesFaultQuery,
  matchesFaultVehicleKeyword,
  toCopyableSummary,
} from './utils/faultHelpers';
import { FaultListScreen } from './screens/FaultListScreen';
import { FaultDetailScreen } from './screens/FaultDetailScreen';
import { FaultEditScreen } from './screens/FaultEditScreen';
import { JsonBackupScreen } from './screens/JsonBackupScreen';

type AppRoute =
  | { name: 'list' }
  | { name: 'detail'; faultId: string }
  | { name: 'create' }
  | { name: 'edit'; faultId: string }
  | { name: 'backup' };

const INITIAL_FILTER: FaultFilterState = {
  searchQuery: '',
  statusFilter: null,
  systemFilter: null,
  vehicleFilter: null,
};

export function App() {
  const isOnline = useOnlineStatus();
  const [isSeeded, setIsSeeded] = useState(false);
  const [route, setRoute] = useState<AppRoute>({ name: 'list' });
  const [filter, setFilter] = useState<FaultFilterState>(INITIAL_FILTER);
  const [toastMessage, setToastMessage] = useState<string | null>(null);

  useEffect(() => {
    ensureInitialSeedIfNeeded()
      .catch(() => undefined)
      .finally(() => setIsSeeded(true));
  }, []);

  // Browser history integration for native back button / iOS swipe back
  useEffect(() => {
    window.history.replaceState({ route: { name: 'list' } }, '');
    const onPopState = (e: PopStateEvent) => {
      const state = e.state as { route?: AppRoute } | null;
      if (state?.route) {
        setRoute(state.route);
      } else {
        setRoute({ name: 'list' });
      }
    };
    window.addEventListener('popstate', onPopState);
    return () => window.removeEventListener('popstate', onPopState);
  }, []);

  const navigateTo = useCallback((nextRoute: AppRoute) => {
    setRoute(nextRoute);
    window.history.pushState({ route: nextRoute }, '');
    window.scrollTo({ top: 0 });
  }, []);

  const navigateBack = useCallback(() => {
    if (window.history.length > 1) {
      window.history.back();
    } else {
      setRoute({ name: 'list' });
    }
  }, []);

  const showToast = useCallback((msg: string) => {
    setToastMessage(msg);
  }, []);

  useEffect(() => {
    if (!toastMessage) return;
    const id = window.setTimeout(() => setToastMessage(null), 2600);
    return () => window.clearTimeout(id);
  }, [toastMessage]);

  const copyToClipboard = useCallback(
    async (text: string, msg: string) => {
      try {
        if (navigator.clipboard?.writeText) {
          await navigator.clipboard.writeText(text);
        } else {
          const ta = document.createElement('textarea');
          ta.value = text;
          ta.style.position = 'fixed';
          ta.style.opacity = '0';
          document.body.appendChild(ta);
          ta.select();
          document.execCommand('copy');
          document.body.removeChild(ta);
        }
        showToast(msg);
      } catch {
        showToast('Kopiëren naar klembord mislukt');
      }
    },
    [showToast]
  );

  const rawFaults = useLiveQuery(async () => {
    const all = await db.faults.toArray();
    return all.sort((a, b) => {
      const dateCmp = b.faultDateIso.localeCompare(a.faultDateIso);
      if (dateCmp !== 0) return dateCmp;
      return b.updatedAtIso.localeCompare(a.updatedAtIso);
    });
  }, []);

  const allFaults = rawFaults ?? [];
  const isLoaded = isSeeded && rawFaults !== undefined;

  const filteredFaults = useMemo(() => {
    return allFaults.filter((record) => {
      if (filter.statusFilter !== null && record.status !== filter.statusFilter) {
        return false;
      }
      if (
        filter.systemFilter !== null &&
        record.systemCategory.toLowerCase() !== filter.systemFilter.toLowerCase()
      ) {
        return false;
      }
      if (
        filter.vehicleFilter !== null &&
        !matchesFaultVehicleKeyword(record, filter.vehicleFilter)
      ) {
        return false;
      }
      return matchesFaultQuery(record, filter.searchQuery);
    });
  }, [allFaults, filter]);

  const counts = useMemo(() => {
    let open = 0;
    let investigating = 0;
    let resolved = 0;
    for (const f of allFaults) {
      if (f.status === 'open') open++;
      else if (f.status === 'in_onderzoek') investigating++;
      else if (f.status === 'opgelost') resolved++;
    }
    return { open, investigating, resolved };
  }, [allFaults]);

  const activeRecord = useMemo(() => {
    if (route.name !== 'detail' && route.name !== 'edit') return undefined;
    return allFaults.find((f) => f.id === route.faultId);
  }, [allFaults, route]);

  const handleSave = async (record: FaultRecord) => {
    await saveFaultRecord(record);
    showToast('Storing opgeslagen');
    navigateBack();
  };

  const handleStatusChange = async (id: string, status: FaultStatus) => {
    await updateFaultStatusById(id, status);
    showToast('Status bijgewerkt');
  };

  const handleDelete = async (id: string) => {
    await deleteFaultById(id);
    showToast('Storing verwijderd');
    navigateBack();
  };

  return (
    <>
      {route.name === 'list' && (
        <FaultListScreen
          allFaultsCount={allFaults.length}
          filteredFaults={filteredFaults}
          openCount={counts.open}
          investigatingCount={counts.investigating}
          resolvedCount={counts.resolved}
          filter={filter}
          isLoaded={isLoaded}
          isOnline={isOnline}
          onSearchChange={(searchQuery) =>
            setFilter((prev) => ({ ...prev, searchQuery }))
          }
          onToggleStatusFilter={(status) =>
            setFilter((prev) => ({
              ...prev,
              statusFilter: prev.statusFilter === status ? null : status,
            }))
          }
          onToggleVehicleFilter={(vehicleKey) =>
            setFilter((prev) => ({
              ...prev,
              vehicleFilter: prev.vehicleFilter === vehicleKey ? null : vehicleKey,
            }))
          }
          onToggleSystemFilter={(system) =>
            setFilter((prev) => ({
              ...prev,
              systemFilter: prev.systemFilter === system ? null : system,
            }))
          }
          onClearAllFilters={() => setFilter(INITIAL_FILTER)}
          onOpenDetail={(faultId) => navigateTo({ name: 'detail', faultId })}
          onCreateNew={() => navigateTo({ name: 'create' })}
          onOpenBackup={() => navigateTo({ name: 'backup' })}
          onCopySummary={(record) =>
            copyToClipboard(
              toCopyableSummary(record),
              'Samenvatting gekopieerd naar klembord'
            )
          }
        />
      )}

      {route.name === 'detail' && (
        <FaultDetailScreen
          record={activeRecord}
          onBack={navigateBack}
          onEdit={(faultId) => navigateTo({ name: 'edit', faultId })}
          onChangeStatus={(status) => handleStatusChange(route.faultId, status)}
          onDelete={() => handleDelete(route.faultId)}
          onCopyText={copyToClipboard}
        />
      )}

      {route.name === 'create' && (
        <FaultEditScreen onBack={navigateBack} onSave={handleSave} />
      )}

      {route.name === 'edit' && (
        <FaultEditScreen
          existingRecord={activeRecord}
          onBack={navigateBack}
          onSave={handleSave}
        />
      )}

      {route.name === 'backup' && (
        <JsonBackupScreen
          totalEntriesCount={allFaults.length}
          onBack={navigateBack}
          onCopyText={copyToClipboard}
          onShowToast={showToast}
        />
      )}

      {/* Toast Notification */}
      {toastMessage && (
        <div className="pointer-events-none fixed inset-x-0 bottom-20 z-50 flex justify-center px-4 pb-safe">
          <div className="rounded-xl border border-[#F5B400]/50 bg-[#162127]/95 px-4 py-2.5 text-xs font-semibold text-[#EAF0F5] shadow-xl backdrop-blur-md">
            {toastMessage}
          </div>
        </div>
      )}
    </>
  );
}

export default App;
