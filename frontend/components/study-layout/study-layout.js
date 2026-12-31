const STUDY_MENU_ITEMS = [
  { key: 'learning-support', label: 'Từ vựng JLPT', icon: 'menu_book', url: '/learning-support' },
  { key: 'grammar', label: 'Ngữ pháp', icon: 'auto_stories', url: '/grammar' },
  { key: 'kanji-dictionary', label: 'Từ điển Kanji', icon: 'translate', url: '/kanji-dictionary' },
  { key: 'flashcards', label: 'Bộ thẻ Flashcard', icon: 'style', url: '/flashcards' }
];

const PAGE_TITLES = {
  'learning-support': 'Tra Cứu Từ Vựng JLPT',
  'grammar': 'Tra Cứu Ngữ Pháp JLPT',
  'kanji-dictionary': 'Từ Điển Chữ Hán (Kanji)',
  'flashcards': 'Bộ Thẻ Flashcard',
  'flashcards-detail': 'Chi Tiết Bộ Thẻ',
  'flashcards-study': 'Học Flashcard',
  'flashcards-match': 'Ghép Thẻ Nhanh'
};

function detectActiveMenu(customKey = null) {
  if (customKey) return customKey;
  const path = window.location.pathname.toLowerCase();
  if (path.includes('grammar')) return 'grammar';
  if (path.includes('kanji')) return 'kanji-dictionary';
  if (path.includes('flashcards')) return 'flashcards';
  return 'learning-support';
}

export function initStudyShell(options = {}) {
  const activeMenu = detectActiveMenu(options.activeMenu);
  const pageTitle = options.pageTitle || PAGE_TITLES[activeMenu] || 'KizunaStudy';

  const sidebarContainer = document.getElementById('learnerSidebarContainer');
  if (sidebarContainer) {
    const linksHtml = STUDY_MENU_ITEMS.map((item) => {
      const isActive = item.key === activeMenu || (item.key === 'flashcards' && activeMenu.startsWith('flashcards'));
      const activeClasses = isActive
        ? 'bg-[#006194] text-white shadow-sm font-bold'
        : 'text-[#334155] hover:bg-[#F1F5F9] hover:text-[#0F172A] font-medium';
      return `
        <a href="${item.url}"
           class="flex items-center gap-3 px-3.5 py-2.5 rounded-xl text-sm transition ${activeClasses}">
          <span class="material-symbols-outlined text-[20px]">${item.icon}</span>
          <span>${item.label}</span>
        </a>
      `;
    }).join('');

    sidebarContainer.innerHTML = `
      <aside class="w-64 shrink-0 h-screen bg-white border-r border-[#E2E8F0] flex flex-col">
        <div class="px-5 py-4 border-b border-[#E2E8F0] flex items-center gap-2.5">
          <img src="/assets/logos/kizuna-logo.png" alt="KizunaStudy" class="w-8 h-8 rounded-lg object-contain" onerror="this.style.display='none'">
          <div>
            <div class="text-sm font-extrabold text-[#0F172A] tracking-tight">KizunaStudy</div>
            <div class="text-[11px] font-medium text-[#64748B]">Tự học tiếng Nhật</div>
          </div>
        </div>
        <nav class="flex-1 p-3 space-y-1.5 overflow-y-auto">
          ${linksHtml}
        </nav>
        <div class="p-3 border-t border-[#E2E8F0] text-[11px] text-[#64748B] px-4">
          Chế độ cá nhân (Local)
        </div>
      </aside>
    `;
  }

  const headerContainer = document.getElementById('learnerHeaderContainer');
  if (headerContainer) {
    headerContainer.innerHTML = `
      <header class="h-14 bg-white border-b border-[#E2E8F0] px-4 sm:px-6 flex items-center justify-between shrink-0">
        <h1 class="text-base sm:text-lg font-bold text-[#0F172A] truncate">${pageTitle}</h1>
        <span class="text-xs font-semibold px-2.5 py-1 rounded-full bg-[#F1F5F9] text-[#475569]">Offline-ready</span>
      </header>
    `;
  }
}

export const initLearnerShell = initStudyShell;
