import { useCallback, useEffect, useState } from 'react';
import { Bot, Send, Languages, RefreshCw } from 'lucide-react';
import { useTranslation } from 'react-i18next';
import LoadingSpinner from '../../components/LoadingSpinner';
import StatusAlert from '../../components/StatusAlert';
import EmptyState from '../../components/EmptyState';
import PaginationBar from '../../components/PaginationBar';
import ServiceUnavailableCard from '../../components/ServiceUnavailableCard';
import { AgriModuleBanner, BotanicalLeafSilhouette } from '../../components/AgriDecorations';
import { AGRI_MEDIA } from '../../utils/agriMedia';
import { operationsService } from '../../services/operationsService';
import { ASSISTANT_LANGUAGES } from '../../utils/constants';
import {
  extractApiError,
  formatDateTime,
  isServiceUnavailableError,
} from '../../utils/formatters';

export default function AiAssistantPage() {
  const { t } = useTranslation();
  const [language, setLanguage] = useState('en');
  const [message, setMessage] = useState('');
  const [history, setHistory] = useState([]);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [totalElements, setTotalElements] = useState(0);
  const [providerUnavailable, setProviderUnavailable] = useState('');
  const [loading, setLoading] = useState(true);
  const [sending, setSending] = useState(false);
  const [error, setError] = useState('');

  const loadHistory = useCallback(async (targetPage = 0) => {
    try {
      const res = await operationsService.getAssistantHistory(targetPage, 10);
      setError('');
      setHistory(res?.data?.content || []);
      setPage(res?.data?.page ?? targetPage);
      setTotalPages(res?.data?.totalPages ?? 0);
      setTotalElements(res?.data?.totalElements ?? 0);
    } catch (err) {
      setError(extractApiError(err, t('assistant.errors.load')));
    } finally {
      setLoading(false);
    }
  }, [t]);

  useEffect(() => {
    let active = true;
    Promise.resolve().then(() => {
      if (active) loadHistory(0);
    });
    return () => {
      active = false;
    };
  }, [loadHistory]);

  const handleSend = async (e) => {
    e.preventDefault();
    if (!message.trim()) return;
    setSending(true);
    setError('');
    setProviderUnavailable('');
    try {
      await operationsService.sendAssistantMessage({
        message: message.trim(),
        language,
      });
      setMessage('');
      await loadHistory(0);
    } catch (err) {
      if (isServiceUnavailableError(err)) {
        setProviderUnavailable(extractApiError(err));
      } else {
        setError(extractApiError(err, t('assistant.errors.send')));
      }
    } finally {
      setSending(false);
    }
  };

  return (
    <div className="space-y-6">
      <AgriModuleBanner
        image={AGRI_MEDIA.mustardField}
        badge={t('assistant.badge')}
        title={t('assistant.title')}
        subtitle={t('assistant.subtitle')}
        action={
          <div className="flex items-center gap-2">
            <Languages className="h-4 w-4 text-[#C47752]" />
            <select
              className="kn-input py-2 w-auto"
              value={language}
              onChange={(e) => setLanguage(e.target.value)}
            >
              {ASSISTANT_LANGUAGES.map((lang) => (
                <option key={lang.code} value={lang.code}>
                  {lang.label}
                </option>
              ))}
            </select>
          </div>
        }
      />

      <StatusAlert
        type="error"
        message={error}
        onClose={() => setError('')}
        action={
          <button
            type="button"
            onClick={() => {
              setLoading(true);
              loadHistory(page);
            }}
            className="inline-flex items-center gap-1 rounded-lg bg-[#C47752] px-2.5 py-1 text-xs font-bold text-[#FAF4E8]"
          >
            <RefreshCw className="h-3.5 w-3.5" />
            {t('common.retry')}
          </button>
        }
      />

      {providerUnavailable && (
        <ServiceUnavailableCard
          title={t('assistant.unavailableTitle')}
          message={providerUnavailable}
          hint={t('assistant.unavailableHint')}
        />
      )}

      <div className="relative overflow-hidden kn-card p-6 space-y-5">
        <div className="pointer-events-none hidden sm:block absolute -right-4 -top-4 opacity-15">
          <BotanicalLeafSilhouette className="h-28 w-28 text-[#657C52]" />
        </div>
        <div className="relative z-10 space-y-4 max-h-[420px] overflow-y-auto pr-1">
          {loading ? (
            <LoadingSpinner label={t('assistant.loading')} />
          ) : history.length === 0 ? (
            <EmptyState
              icon={Bot}
              image={AGRI_MEDIA.agriculturalSunrise}
              title={t('assistant.emptyTitle')}
              description={t('assistant.emptyDesc')}
            />
          ) : (
            history.map((turn) => (
              <div key={turn.id} className="space-y-2 border-b border-[#D8C39A] pb-4 last:border-0">
                <div className="flex justify-end">
                  <div className="max-w-xl rounded-2xl rounded-tr-sm bg-[#164E4A] px-4 py-2.5 text-sm text-[#FAF4E8]">
                    <p>{turn.userMessage}</p>
                    <p className="mt-1 text-[10px] text-[#E8DCC4]">
                      {t('assistant.langMeta', { lang: turn.language, date: formatDateTime(turn.createdAt) })}
                    </p>
                  </div>
                </div>
                {turn.assistantReply && (
                  <div className="flex justify-start">
                    <div className="max-w-xl rounded-2xl rounded-tl-sm bg-[#E1D2B1] border border-[#D8C39A] px-4 py-2.5 text-sm text-[#164E4A]">
                      <p className="whitespace-pre-line">{turn.assistantReply}</p>
                      <p className="mt-1 text-[10px] text-[#C47752]">
                        {t('common.source')}: {turn.providerSource || t('assistant.aiProvider')}
                      </p>
                    </div>
                  </div>
                )}
              </div>
            ))
          )}
        </div>

        <form onSubmit={handleSend} className="flex gap-3 pt-2 border-t border-[#D8C39A]">
          <input
            type="text"
            className="kn-input flex-1"
            placeholder={t('assistant.placeholder')}
            value={message}
            onChange={(e) => setMessage(e.target.value)}
            disabled={sending}
          />
          <button type="submit" disabled={sending || !message.trim()} className="kn-btn-primary shrink-0">
            <Send className="h-4 w-4" />
            {sending ? t('assistant.sending') : t('assistant.send')}
          </button>
        </form>

        <PaginationBar
          page={page}
          totalPages={totalPages}
          totalElements={totalElements}
          onPageChange={(nextPage) => {
            setLoading(true);
            loadHistory(nextPage);
          }}
        />
      </div>
    </div>
  );
}
