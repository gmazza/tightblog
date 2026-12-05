<template>
  <div id="passwordMatchMessage" role="status" aria-live="polite">
    <span v-if="passwordConfirm" :class="passwordsMatch ? 'text-success' : 'text-danger'">
      {{ $t(passwordsMatch ? 'userEdit.passwordsMatch' : 'userEdit.passwordsDoNotMatch') }}
    </span>
  </div>
</template>

<script lang="ts">
export default {
  props: {
    password: String,
    passwordConfirm: String
  },
  computed: {
    passwordsMatch(): boolean {
      return !!this.password && this.password === this.passwordConfirm
    }
  }
}
</script>
