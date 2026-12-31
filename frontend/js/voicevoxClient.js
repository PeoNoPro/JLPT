// Offline-only Japanese speech helper using browser Web Speech API (no external VOICEVOX server)
export const voicevoxClient = {
  async speak(text) {
    if (!text || typeof window === 'undefined' || !('speechSynthesis' in window)) return;
    try {
      window.speechSynthesis.cancel();
      const utter = new SpeechSynthesisUtterance(String(text));
      utter.lang = 'ja-JP';
      utter.rate = 0.95;
      window.speechSynthesis.speak(utter);
    } catch (_) {
      // Ignore TTS errors in headless/unsupported environments
    }
  },
  async speakWithButton(text, btn) {
    if (btn) btn.classList.add('opacity-70');
    try {
      await this.speak(text);
    } finally {
      if (btn) setTimeout(() => btn.classList.remove('opacity-70'), 300);
    }
  }
};
