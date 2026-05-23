import { defineStore } from 'pinia';
import { ref, computed } from 'vue';

export const useSearchStore = defineStore('search', () => {
  const selectedMemberId = ref(null);
  const selectedMemberName = ref('');
  const searchMode = ref('personal');

  const isFamilyMode = computed(() => searchMode.value === 'family');

  function setMember(memberId, memberName) {
    selectedMemberId.value = memberId;
    selectedMemberName.value = memberName || '';
    searchMode.value = 'personal';
  }

  function setFamilyMode() {
    searchMode.value = 'family';
    selectedMemberId.value = null;
    selectedMemberName.value = '';
  }

  function clearMember() {
    selectedMemberId.value = null;
    selectedMemberName.value = '';
    searchMode.value = 'personal';
  }

  function clearAll() {
    selectedMemberId.value = null;
    selectedMemberName.value = '';
    searchMode.value = 'personal';
  }

  return {
    selectedMemberId,
    selectedMemberName,
    searchMode,
    isFamilyMode,
    setMember,
    setFamilyMode,
    clearMember,
    clearAll
  };
});
