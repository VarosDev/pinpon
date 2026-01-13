import { Edit2, Trash2 } from 'lucide-react';

interface Column<T> {
    header: string;
    accessor: keyof T | ((item: T) => React.ReactNode);
    className?: string; // Optional for width control
}

interface AdminTableProps<T> {
    data: T[];
    columns: Column<T>[];
    onEdit?: (item: T) => void;
    onDelete?: (item: T) => void;
    isLoading?: boolean;
}

export function AdminTable<T>({
    data,
    columns,
    onEdit,
    onDelete,
    isLoading
}: AdminTableProps<T>) {
    if (isLoading) {
        return (
            <div className="w-full h-32 flex items-center justify-center text-slate-500">
                Chargement...
            </div>
        );
    }

    if (data.length === 0) {
        return (
            <div className="w-full h-32 flex items-center justify-center text-slate-500 bg-slate-800/30 rounded-lg border border-slate-800">
                Aucune donnée disponible.
            </div>
        );
    }

    return (
        <div className="overflow-x-auto rounded-lg border border-slate-800">
            <table className="w-full text-left text-sm">
                <thead className="bg-slate-800 text-slate-400 font-medium">
                    <tr>
                        {columns.map((col, idx) => (
                            <th key={idx} className={`px-4 py-3 ${col.className || ''}`}>
                                {col.header}
                            </th>
                        ))}
                        {(onEdit || onDelete) && (
                            <th className="px-4 py-3 text-right">Actions</th>
                        )}
                    </tr>
                </thead>
                <tbody className="divide-y divide-slate-800 bg-slate-900/50">
                    {data.map((item, rowIdx) => (
                        <tr key={rowIdx} className="hover:bg-slate-800/50 transition-colors">
                            {columns.map((col, colIdx) => (
                                <td key={colIdx} className="px-4 py-3 text-slate-300">
                                    {typeof col.accessor === 'function'
                                        ? col.accessor(item)
                                        : (item[col.accessor] as React.ReactNode)}
                                </td>
                            ))}
                            {(onEdit || onDelete) && (
                                <td className="px-4 py-3 text-right space-x-2">
                                    {onEdit && (
                                        <button
                                            onClick={() => onEdit(item)}
                                            className="p-1 text-slate-400 hover:text-indigo-400 transition-colors"
                                            title="Modifier"
                                        >
                                            <Edit2 className="h-4 w-4" />
                                        </button>
                                    )}
                                    {onDelete && (
                                        <button
                                            onClick={() => onDelete(item)}
                                            className="p-1 text-slate-400 hover:text-red-400 transition-colors"
                                            title="Supprimer"
                                        >
                                            <Trash2 className="h-4 w-4" />
                                        </button>
                                    )}
                                </td>
                            )}
                        </tr>
                    ))}
                </tbody>
            </table>
        </div>
    );
}
