import pluginVue from 'eslint-plugin-vue';
import prettier from '@vue/eslint-config-prettier';

export default [
    {
        ignores: ['dist/**', 'node_modules/**', '.eslintrc.cjs', 'coverage/**']
    },
    ...pluginVue.configs['flat/essential'],
    {
        rules: {
            'comma-dangle': 'off',
            'no-unused-vars': 'warn'
        }
    },
    {
        files: ['src/layouts/**/*.vue', 'src/views/error/**/*.vue', 'src/components/common/Preloader.vue'],
        rules: {
            'vue/multi-word-component-names': 'off'
        }
    },
    prettier,
    {
        rules: {
            'prettier/prettier': ['warn', { endOfLine: 'auto' }]
        }
    }
];
