import { reactive } from "vue";

const noticeState = reactive({
  visible: false,
  tone: "success",
  title: "",
  message: "",
  timer: null
});

export const useNotice = () => {
  const showNotice = ({ title, message = "", tone = "success", duration = 2600 }) => {
    if (noticeState.timer) {
      clearTimeout(noticeState.timer);
    }
    noticeState.visible = true;
    noticeState.tone = tone;
    noticeState.title = title;
    noticeState.message = message;
    noticeState.timer = setTimeout(() => {
      noticeState.visible = false;
    }, duration);
  };

  const closeNotice = () => {
    if (noticeState.timer) {
      clearTimeout(noticeState.timer);
    }
    noticeState.visible = false;
  };

  return {
    noticeState,
    showNotice,
    closeNotice
  };
};
