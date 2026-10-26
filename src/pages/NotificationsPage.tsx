import React, { useState, useMemo } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  Search,
  Filter,
  PlusCircle,
  Eye,
  Trash2,
  ChevronLeft,
  ChevronRight,
  ArrowUpDown,
  RotateCcw,
  SlidersHorizontal
} from 'lucide-react';
import { useNotifications } from '../state/NotificationProvider';
import { StatusBadge } from '../components/feedback/StatusBadge';
import { PriorityBadge } from '../components/cards/PriorityBadge';
import { NotificationDetailModal } from '../components/dialogs/NotificationDetailModal';
import { EmptyState } from '../components/feedback/EmptyState';
import { filterNotifications, sortNotifications } from '../utils/notificationFilters';
import { formatDate } from '../utils/formatters';
import {
  NotificationItem,
  NotificationFilterOptions,
  NotificationSortOptions,
  NotificationStatus
} from '../types/notification';

export const NotificationsPage: React.FC = () => {
  const navigate = useNavigate();
  const { notifications, deleteNotification, updateStatus, tablePageSize, setTablePageSize } = useNotifications();

  // Filters state
  const [filters, setFilters] = useState<NotificationFilterOptions>({
    searchQuery: '',
    source: 'all',
    category: 'all',
    status: 'all',
    priorityTier: 'all'
  });

  // Sort state
  const [sort, setSort] = useState<NotificationSortOptions>({
    field: 'createdAt',
    direction: 'desc'
  });

  // Pagination state
  const [currentPage, setCurrentPage] = useState(1);
  const [selectedNotification, setSelectedNotification] = useState<NotificationItem | null>(null);

  // Filtered and sorted data
  const filteredData = useMemo(() => {
    const filtered = filterNotifications(notifications, filters);
    return sortNotifications(filtered, sort);
  }, [notifications, filters, sort]);

  // Pagination calculation
  const totalItems = filteredData.length;
  const totalPages = Math.max(1, Math.ceil(totalItems / tablePageSize));
  const validCurrentPage = Math.min(currentPage, totalPages);

  const paginatedData = useMemo(() => {
    const startIndex = (validCurrentPage - 1) * tablePageSize;
    return filteredData.slice(startIndex, startIndex + tablePageSize);
  }, [filteredData, validCurrentPage, tablePageSize]);

  // Reset filters
  const handleClearFilters = () => {
    setFilters({
      searchQuery: '',
      source: 'all',
      category: 'all',
      status: 'all',
      priorityTier: 'all'
    });
    setCurrentPage(1);
  };

  const handleSortChange = (field: NotificationSortOptions['field']) => {
    setSort(prev => ({
      field,
      direction: prev.field === field && prev.direction === 'desc' ? 'asc' : 'desc'
    }));
  };

  const hasActiveFilters =
    filters.searchQuery.trim() !== '' ||
    filters.source !== 'all' ||
    filters.category !== 'all' ||
    filters.status !== 'all' ||
    filters.priorityTier !== 'all';

  return (
    <div className="space-y-5">
      {/* Page Header */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 pb-2 border-b border-sand-border">
        <div>
          <h2 className="text-xl sm:text-2xl font-bold text-sand-text">
            Notifications
          </h2>
          <p className="text-xs sm:text-sm text-sand-text-secondary mt-1">
            Search, inspect, and manage notification records across all channels.
          </p>
        </div>

        <button
          onClick={() => navigate('/submit')}
          className="inline-flex items-center justify-center gap-2 px-3.5 py-2 text-xs font-medium rounded-md bg-sand-accent text-white dark:text-sand-text hover:bg-sand-accent-hover transition-colors shadow-sm self-start sm:self-auto"
        >
          <PlusCircle className="w-4 h-4" />
          Submit Notification
        </button>
      </div>

      {/* Filter and Search Bar Controls */}
      <div className="bg-sand-surface border border-sand-border rounded-lg p-4 shadow-subtle space-y-3">
        {/* Search Input Row */}
        <div className="flex flex-col md:flex-row gap-3">
          <div className="relative flex-1">
            <Search className="w-4 h-4 absolute left-3 top-1/2 -translate-y-1/2 text-sand-text-secondary" />
            <input
              type="text"
              value={filters.searchQuery}
              onChange={e => {
                setFilters(prev => ({ ...prev, searchQuery: e.target.value }));
                setCurrentPage(1);
              }}
              placeholder="Search by ID (NTF-...), sender, or message content..."
              className="w-full pl-9 pr-4 py-2 text-xs bg-sand-surface-secondary/40 border border-sand-border rounded-md text-sand-text placeholder:text-sand-text-secondary/70 focus:outline-none focus:border-sand-border-strong"
            />
          </div>

          <div className="flex items-center gap-2">
            {hasActiveFilters && (
              <button
                onClick={handleClearFilters}
                className="px-3 py-2 text-xs font-medium text-sand-text-secondary hover:text-sand-text bg-sand-surface-secondary/70 border border-sand-border rounded-md transition-colors flex items-center gap-1.5"
              >
                <RotateCcw className="w-3.5 h-3.5" />
                Clear Filters
              </button>
            )}
          </div>
        </div>

        {/* Filter Dropdowns Grid */}
        <div className="grid grid-cols-2 sm:grid-cols-4 gap-2.5 pt-1 text-xs">
          {/* Source Filter */}
          <div>
            <label className="block text-[11px] font-medium text-sand-text-secondary mb-1">
              Source Channel
            </label>
            <select
              value={filters.source}
              onChange={e => {
                setFilters(prev => ({ ...prev, source: e.target.value }));
                setCurrentPage(1);
              }}
              className="w-full py-1.5 px-2 bg-sand-surface border border-sand-border rounded-md text-sand-text focus:outline-none focus:border-sand-border-strong text-xs"
            >
              <option value="all">All Sources</option>
              <option value="Email">Email</option>
              <option value="GitHub">GitHub</option>
              <option value="College Portal">College Portal</option>
              <option value="Chat">Chat</option>
              <option value="System Alert">System Alert</option>
              <option value="Other">Other</option>
            </select>
          </div>

          {/* Category Filter */}
          <div>
            <label className="block text-[11px] font-medium text-sand-text-secondary mb-1">
              Category
            </label>
            <select
              value={filters.category}
              onChange={e => {
                setFilters(prev => ({ ...prev, category: e.target.value }));
                setCurrentPage(1);
              }}
              className="w-full py-1.5 px-2 bg-sand-surface border border-sand-border rounded-md text-sand-text focus:outline-none focus:border-sand-border-strong text-xs"
            >
              <option value="all">All Categories</option>
              <option value="Academic">Academic</option>
              <option value="Development">Development</option>
              <option value="Personal">Personal</option>
              <option value="System">System</option>
              <option value="General">General</option>
            </select>
          </div>

          {/* Status Filter */}
          <div>
            <label className="block text-[11px] font-medium text-sand-text-secondary mb-1">
              Status
            </label>
            <select
              value={filters.status}
              onChange={e => {
                setFilters(prev => ({ ...prev, status: e.target.value }));
                setCurrentPage(1);
              }}
              className="w-full py-1.5 px-2 bg-sand-surface border border-sand-border rounded-md text-sand-text focus:outline-none focus:border-sand-border-strong text-xs"
            >
              <option value="all">All Statuses</option>
              <option value="pending">Pending</option>
              <option value="processing">Processing</option>
              <option value="processed">Processed</option>
              <option value="failed">Failed</option>
            </select>
          </div>

          {/* Priority Tier Filter */}
          <div>
            <label className="block text-[11px] font-medium text-sand-text-secondary mb-1">
              Priority Tier
            </label>
            <select
              value={filters.priorityTier}
              onChange={e => {
                setFilters(prev => ({ ...prev, priorityTier: e.target.value }));
                setCurrentPage(1);
              }}
              className="w-full py-1.5 px-2 bg-sand-surface border border-sand-border rounded-md text-sand-text focus:outline-none focus:border-sand-border-strong text-xs"
            >
              <option value="all">All Tiers</option>
              <option value="critical">Critical (90–100)</option>
              <option value="high">High (70–89)</option>
              <option value="medium">Medium (40–69)</option>
              <option value="low">Low (0–39)</option>
            </select>
          </div>
        </div>
      </div>

      {/* Table Container */}
      <div className="bg-sand-surface border border-sand-border rounded-lg shadow-subtle overflow-hidden">
        {/* Table summary bar */}
        <div className="px-4 py-2.5 bg-sand-surface-secondary/30 border-b border-sand-border flex flex-col sm:flex-row sm:items-center justify-between text-xs text-sand-text-secondary gap-2">
          <div>
            Showing <strong className="text-sand-text">{filteredData.length}</strong> records
            {hasActiveFilters && <span> (filtered from {notifications.length} total)</span>}
          </div>

          <div className="flex items-center gap-3">
            <span className="flex items-center gap-1">
              Page size:
              <select
                value={tablePageSize}
                onChange={e => {
                  setTablePageSize(Number(e.target.value));
                  setCurrentPage(1);
                }}
                className="ml-1 py-0.5 px-1.5 bg-sand-surface border border-sand-border rounded text-sand-text text-xs"
              >
                <option value={5}>5</option>
                <option value={10}>10</option>
                <option value={20}>20</option>
                <option value={50}>50</option>
              </select>
            </span>
          </div>
        </div>

        {/* Table or Empty State */}
        {paginatedData.length === 0 ? (
          <div className="p-8">
            <EmptyState
              title="No notifications found"
              description="No notification records matched your filter or search query. Try broadening your criteria."
              actionText="Reset All Filters"
              onAction={handleClearFilters}
            />
          </div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left border-collapse text-xs">
              <thead>
                <tr className="border-b border-sand-border bg-sand-surface-secondary/40 text-sand-text-secondary uppercase text-[11px] tracking-wider">
                  <th className="py-2.5 px-4 font-semibold">ID</th>
                  <th className="py-2.5 px-4 font-semibold">Source</th>
                  <th className="py-2.5 px-4 font-semibold">Sender</th>
                  <th className="py-2.5 px-4 font-semibold">Message Preview</th>
                  <th className="py-2.5 px-4 font-semibold">Category</th>
                  <th
                    className="py-2.5 px-4 font-semibold cursor-pointer hover:text-sand-text select-none"
                    onClick={() => handleSortChange('priorityScore')}
                  >
                    <span className="inline-flex items-center gap-1">
                      Score
                      <ArrowUpDown className="w-3 h-3" />
                    </span>
                  </th>
                  <th className="py-2.5 px-4 font-semibold">Status</th>
                  <th
                    className="py-2.5 px-4 font-semibold cursor-pointer hover:text-sand-text select-none"
                    onClick={() => handleSortChange('createdAt')}
                  >
                    <span className="inline-flex items-center gap-1">
                      Created At
                      <ArrowUpDown className="w-3 h-3" />
                    </span>
                  </th>
                  <th className="py-2.5 px-4 font-semibold text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-sand-border">
                {paginatedData.map(item => (
                  <tr
                    key={item.id}
                    onClick={() => setSelectedNotification(item)}
                    className="hover:bg-sand-surface-secondary/30 cursor-pointer transition-colors"
                  >
                    <td className="py-3 px-4 font-mono font-medium text-sand-text">
                      {item.id}
                    </td>
                    <td className="py-3 px-4 font-medium text-sand-text">
                      {item.source}
                    </td>
                    <td className="py-3 px-4 text-sand-text-secondary max-w-[120px] truncate" title={item.sender}>
                      {item.sender}
                    </td>
                    <td className="py-3 px-4 max-w-xs truncate text-sand-text-secondary" title={item.message}>
                      {item.message}
                    </td>
                    <td className="py-3 px-4 text-sand-text-secondary">
                      {item.category}
                    </td>
                    <td className="py-3 px-4">
                      <PriorityBadge score={item.priorityScore} />
                    </td>
                    <td className="py-3 px-4">
                      <StatusBadge status={item.status} size="sm" />
                    </td>
                    <td className="py-3 px-4 text-sand-text-secondary tabular-nums whitespace-nowrap">
                      {formatDate(item.createdAt)}
                    </td>
                    <td className="py-3 px-4 text-right">
                      <div className="flex items-center justify-end gap-1.5">
                        <button
                          onClick={e => {
                            e.stopPropagation();
                            setSelectedNotification(item);
                          }}
                          className="p-1 rounded text-sand-text-secondary hover:text-sand-text hover:bg-sand-muted/30 transition-colors"
                          title="View Details"
                        >
                          <Eye className="w-4 h-4" />
                        </button>
                        <button
                          onClick={e => {
                            e.stopPropagation();
                            if (window.confirm(`Remove demo notification ${item.id}?`)) {
                              deleteNotification(item.id);
                            }
                          }}
                          className="p-1 rounded text-sand-text-secondary hover:text-status-failed-text hover:bg-status-failed-bg transition-colors"
                          title="Delete Record (Demo)"
                        >
                          <Trash2 className="w-4 h-4" />
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}

        {/* Pagination Footer */}
        {totalPages > 1 && (
          <div className="p-3.5 border-t border-sand-border flex items-center justify-between text-xs text-sand-text-secondary">
            <span>
              Page <strong className="text-sand-text">{validCurrentPage}</strong> of{' '}
              <strong className="text-sand-text">{totalPages}</strong>
            </span>

            <div className="flex items-center gap-1.5">
              <button
                onClick={() => setCurrentPage(p => Math.max(1, p - 1))}
                disabled={validCurrentPage <= 1}
                className="p-1.5 rounded border border-sand-border bg-sand-surface disabled:opacity-40 disabled:cursor-not-allowed hover:bg-sand-surface-secondary text-sand-text transition-colors"
                aria-label="Previous page"
              >
                <ChevronLeft className="w-4 h-4" />
              </button>

              <span className="px-2 font-medium text-sand-text">
                {validCurrentPage}
              </span>

              <button
                onClick={() => setCurrentPage(p => Math.min(totalPages, p + 1))}
                disabled={validCurrentPage >= totalPages}
                className="p-1.5 rounded border border-sand-border bg-sand-surface disabled:opacity-40 disabled:cursor-not-allowed hover:bg-sand-surface-secondary text-sand-text transition-colors"
                aria-label="Next page"
              >
                <ChevronRight className="w-4 h-4" />
              </button>
            </div>
          </div>
        )}
      </div>

      {/* Detail Modal */}
      <NotificationDetailModal
        notification={selectedNotification}
        isOpen={Boolean(selectedNotification)}
        onClose={() => setSelectedNotification(null)}
        onUpdateStatus={(id, st) => {
          updateStatus(id, st);
          if (selectedNotification && selectedNotification.id === id) {
            setSelectedNotification(prev => prev ? { ...prev, status: st } : null);
          }
        }}
      />
    </div>
  );
};
